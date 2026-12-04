from __future__ import annotations

import os
import re
import time
from dataclasses import dataclass
from pathlib import Path
from threading import Lock

ASR_MODEL = "Systran/faster-whisper-small.en"
ASR_REVISION = "d1d751a5f8271d482d14ca55d9e2deeebbae577f"
TRANSLATION_MODEL = "facebook/nllb-200-distilled-600M"
TRANSLATION_REVISION = "f8d333a098d19b4fd9a8b18f94170487ad3f821d"


@dataclass(frozen=True)
class Speech:
    start_s: float
    end_s: float
    english: str
    persian: str
    asr_ms: float
    translation_ms: float


def clean_text(text: str, limit: int = 180) -> str:
    # Plain text, never HTML; remove directional overrides/control codes, retain Persian ZWNJ.
    text = re.sub(r"[\x00-\x1f\x7f\u202a-\u202e\u2066-\u2069]", " ", text)
    return " ".join(text.split())[:limit].strip()


class LocalModels:
    """One GPU queue shared by at most two channel workers; pinned, local model weights.

    Whisper is MIT. NLLB is CC-BY-NC-4.0/research-oriented: this adapter is an experimental,
    non-commercial prototype, not a licence for commercial or certified translation.
    """

    def __init__(self, *, device: str = "cuda", cache: Path | None = None):
        os.environ.setdefault("HF_HUB_DISABLE_IMPLICIT_TOKEN", "1")
        os.environ.setdefault("HF_HUB_DISABLE_TELEMETRY", "1")
        import torch
        from huggingface_hub import snapshot_download
        from transformers import AutoModelForSeq2SeqLM, AutoTokenizer

        self.torch = torch
        if device == "cuda" and not torch.cuda.is_available():
            raise RuntimeError("CUDA requested but unavailable; select CPU explicitly for a slower test")
        self.device = device
        self._dll_handles = []
        if os.name == "nt" and device == "cuda":
            self._dll_handles.append(os.add_dll_directory(str(Path(torch.__file__).parent / "lib")))
        from faster_whisper import WhisperModel

        folder = snapshot_download(
            ASR_MODEL, revision=ASR_REVISION, cache_dir=str(cache) if cache else None,
            allow_patterns=["config.json", "model.bin", "tokenizer.json", "vocabulary.*", "preprocessor_config.json"],
        )
        self.asr = WhisperModel(folder, device=device, compute_type="float16" if device == "cuda" else "int8",
                                cpu_threads=4, num_workers=1)
        self.tokenizer = AutoTokenizer.from_pretrained(
            TRANSLATION_MODEL, revision=TRANSLATION_REVISION, src_lang="eng_Latn",
            cache_dir=str(cache) if cache else None, trust_remote_code=False,
        )
        self.translator = AutoModelForSeq2SeqLM.from_pretrained(
            TRANSLATION_MODEL, revision=TRANSLATION_REVISION,
            cache_dir=str(cache) if cache else None, trust_remote_code=False,
            dtype=torch.float16 if device == "cuda" else torch.float32,
        ).to(device).eval()
        self.target = self.tokenizer.convert_tokens_to_ids("pes_Arab")
        self.lock = Lock()

    def close(self):
        with self.lock:
            self.asr.model.unload_model()
            self.translator.to("cpu")
            if self.device == "cuda":
                self.torch.cuda.empty_cache()

    def translate(self, text: str) -> str:
        text = clean_text(text, 300)
        if not text:
            return ""
        inputs = self.tokenizer(text, return_tensors="pt", truncation=True, max_length=160).to(self.device)
        with self.torch.inference_mode():
            output = self.translator.generate(**inputs, forced_bos_token_id=self.target,
                                              max_new_tokens=128, num_beams=1, do_sample=False)
        result = clean_text(self.tokenizer.batch_decode(output, skip_special_tokens=True)[0])
        if not re.search(r"[\u0621-\u063a\u0641-\u064a\u067e\u0686\u0698\u06af]", result):
            raise RuntimeError("Translation did not produce usable Persian")
        return result

    def process(self, samples) -> list[Speech]:
        # A failed/slow producer must not build an unbounded inference backlog.
        with self.lock:
            started = time.monotonic()
            segments, _ = self.asr.transcribe(samples, language="en", beam_size=1, temperature=0,
                                              condition_on_previous_text=False, vad_filter=True,
                                              vad_parameters={"min_silence_duration_ms": 350},
                                              no_speech_threshold=.6)
            decoded = [s for s in segments if s.no_speech_prob < .6 and s.avg_logprob > -1.2]
            asr_ms = (time.monotonic() - started) * 1000
            result = []
            for segment in decoded:
                english = clean_text(segment.text, 300)
                if not english or segment.end <= segment.start:
                    continue
                before = time.monotonic()
                persian = self.translate(english)
                result.append(Speech(segment.start, segment.end, english, persian, asr_ms,
                                     (time.monotonic() - before) * 1000))
            return result
