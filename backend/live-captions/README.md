# Local Persian captions — experimental P1C backend

This is real off-device English ASR → Persian machine translation → timestamped text, not voiceover. The TV only polls small JSON responses over pinned TLS and draws text. This checkpoint proves the pipeline on creator-owned test speech. **It does not enable DW/France24 live translation in the production catalogue.** See [channel and test results](../../docs/p1c/verification.md).

## Runtime and model choice

Python 3.11, PyAV audio decoding, **Faster-Whisper small.en** (MIT) and **NLLB distilled 600M**. Model revisions are pinned in `amin_captions/inference.py`; remote Python model code is disabled. GPU inference is serialized across at most two allowlisted channels. No paid API/account is used. NLLB weights are **CC-BY-NC-4.0**, research-oriented and explicitly not released for production deployment: this is an experimental, non-commercial adapter, not an unrestricted commercial translation service. Translations can be wrong and sentences split at six-second boundaries.

The tested Windows GPU stack is Torch 2.6.0/cu124 + CTranslate2 4.9.2; Torch's DLL directory is added only inside this process. Nothing is installed system-wide. CPU mode is explicit and has not been latency-benchmarked. ModelScope GPU notebooks require an allocated session/account and have no demonstrated permanent free runtime here. Qwen3-ASR's documented streaming path is vLLM-only without streaming timestamps, making it a poorer initial match for this Windows host and programme-clock transport. FunASR remains an alternative, not a separately benchmarked model in this checkpoint. Primary references:

- [Faster-Whisper](https://github.com/SYSTRAN/faster-whisper), [Qwen3-ASR](https://github.com/QwenLM/Qwen3-ASR), [FunASR](https://github.com/modelscope/FunASR).
- [ModelScope notebook guide](https://github.com/modelscope/ms-cookbook/blob/main/content/chapters/chapter-07.md), [NLLB model card/licence](https://huggingface.co/facebook/nllb-200-distilled-600M).

## Install in a dedicated environment

From this directory, using Python 3.11 and an existing NVIDIA driver:

```powershell
python -m venv .venv
.venv/Scripts/python -m pip install torch==2.6.0 --index-url https://download.pytorch.org/whl/cu124
.venv/Scripts/python -m pip install -c constraints-tested.txt -e '.[inference,test]'
.venv/Scripts/python -m pytest tests -q
```

Linux uses `.venv/bin/python`; the protocol tests need only `.[test]` and never download models. Inference downloads several GB of public model weights once. Allow time/disk space; use a model cache outside source/synced folders. Do not copy model weights, captures, virtual environments, tokens or private keys into GitHub/artifacts. Keep normal HTTPS verification on. If a managed network uses an enterprise CA, trust the owner's existing CA in this isolated environment; never set `verify=False` or disable certificate checks.

## Authorised, reproducible fixture

An existing FFmpeg with libx264 is needed **only to generate the QA test stream**, not for backend inference or the TV. No broadcaster recording is downloaded. In a separate PowerShell terminal:

```powershell
$fixture = Join-Path $env:TEMP 'AminOwnedCaptionFixture'
./tools/owned_fixture.ps1 -Ffmpeg 'C:/path/to/ffmpeg.exe' -OutputDirectory $fixture
.venv/Scripts/python tools/serve_fixture.py $fixture
```

The first command reports the hidden producer's PID. Stop that specific process after testing. The second serves only generated HLS files on **127.0.0.1:18766**. The media combines our own English test sentences, an installed English Windows system voice and a generated test pattern. It is not DW/France24 news, even though the allowlisted IDs exercise their UI paths. Other operating systems can supply their own permitted, timestamped HLS test media.

In another terminal:

```powershell
$state = Join-Path $env:LOCALAPPDATA 'AminTVLiveCaptionsQA'
.venv/Scripts/python -m amin_captions.cli --config examples/owned-media.json --state $state --models 'C:/private-model-cache'
```

`--state` must be a **new dedicated private directory outside the repository and OneDrive**. The service removes inherited Windows permissions and grants only the current owner access (POSIX mode 0700/0600). It creates a self-signed TLS certificate/key and stores scoped read tokens there. Never point this option at a directory containing unrelated files. The owner console prints the certificate SHA-256 and one-use six-digit pairing code (five minutes, ten attempts). Restart for a new code. Up to eight paired tokens; to revoke all, stop the service and remove only its `tokens.json`. Certificate replacement requires re-pairing.

Default binding is loopback. We made **no firewall/router/tunnel changes**. For the named disposable emulator only, use explicit-serial `adb reverse tcp:18765 tcp:8765` and `tcp:18766 tcp:18766`. The first TV endpoint is then `https://127.0.0.1:18765`. Settings → «اتصال سرویس زیرنویس» accepts the address, independently checked fingerprint and code. Its scoped token is encrypted using Android Keystore; it is not embedded in the APK. A test harness supplies a temporary owned-media channel to the preview; ordinary production tiles still use the unchanged catalogue. See `P1cCaptionPipelineTest` for the opt-in actual-model test and `P1cCaptionUiTest` for ordinary CI controls.

There is deliberately no public caption server or automatic source override. A real TV on another network cannot reach loopback. A later owner-approved deployment must establish a reachable private HTTPS endpoint, source permission and verified native catalogue source. No source URL can be supplied by a TV request; trusted local config supplies only `dw-english` / `france24-english` and requires permission/attribution. Do not configure a broadcaster until its permitted audio use is established. The native TV URL and configured source must hash identically; an alternative source cancels captions until explicitly enabled for a matching approved feed.

For the full opt-in trial, install the preview and its matching test APK **only on a named disposable emulator**. In a private temporary file outside Git/synced folders, put the service's current console code and public pin: `{"address":"https://127.0.0.1:18765","pin":"<64 verified hex digits>","code":"<6 digits>"}`. From the repository root, set `ANDROID_HOME`, `ANDROID_SERIAL=emulator-…`, `AMIN_CAPTION_QA_AVD` to its exact name, then run `node scripts/check-live-captions.cjs C:/private-temp/pair.json`. The script rejects physical serials, performs the real caption-port outage/recovery check and saves public evidence under `app/build/outputs/live-caption-checks`. Default backend port is 8765; override `AMIN_CAPTION_BACKEND_PORT` only for an explicitly selected local test service. Delete the temporary code file afterwards. No canned captions are supplied by this controller.

## Protocol and failure behavior

`POST /v1/pair` exchanges a valid expiring code for a random read token. Authenticated `GET /v1/channels` lists configured capabilities; `GET /v1/captions?channel=…&epoch=…&after=…` returns protocol v1. No generic URL fetch, media relay, transcript log or API key endpoint exists. TLS 1.2+ and the owner-verified exact leaf-certificate pin protect credentials; redirects are disabled. Pairing is rate limited; requests, cue count, text, response bytes, connections and timeouts are bounded. The caption-specific trust configuration does not alter Media3 or system trust.

Events carry an epoch, monotonic sequence, source fingerprint, programme start/end, production time and expiry. Media3 HLS `windowStartTimeMs + currentPosition` follows the same programme clock as HLS `EXT-X-PROGRAM-DATE-TIME`. A server-time/elapsed-time deadline avoids dependence on the TV wall clock. No programme clock means no captions. The app does not delay video to manufacture synchronization.

Workers start only while a paired TV polls and idle after 15 seconds. They choose the newest complete segment on join/recovery; no historical catch-up queue. Only unencrypted timestamped HLS media playlists with 0–10 second segments are supported. Cross-origin segment URLs, master playlists, missing timestamps, excessive payloads and encrypted media are rejected rather than bypassed. Audio only is decoded/resampled to 16kHz mono. Capture/inference failure clears captions; silence generates no fake text. Discontinuities reset the epoch. The TV discards duplicates, malformed batches, expired and out-of-order events, hides on pause/buffering, cancels on source/channel/Back/app stop and retries transport with bounded backoff. No stale headline is held after its content time ends.

## Operation and cost

API/subscription fees in this trial: **€0**. The computer must remain powered on and reachable while captions are used; electricity and network costs remain. Idle service holds loaded models in RAM/VRAM but performs no ASR without active viewers. This is not an always-on cloud service. A notebook being free today is not a permanent hosting plan. No paid service, subscription, stable release, production catalogue publication or family-device installation is authorized by this setup.
