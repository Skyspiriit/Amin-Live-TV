param([Parameter(Mandatory=$true)][string]$Ffmpeg,[Parameter(Mandatory=$true)][string]$OutputDirectory)
$ErrorActionPreference='Stop'
New-Item -ItemType Directory -Force -Path $OutputDirectory | Out-Null
$directory=(Resolve-Path -LiteralPath $OutputDirectory).Path
$voice=New-Object -ComObject SAPI.SpVoice
$english=$null
foreach($candidate in $voice.GetVoices()){
    if($candidate.GetAttribute('Language') -match '(^|;)409(;|$)'){$english=$candidate;break}
}
if($null -eq $english){throw 'An installed English system voice is required for this owned QA fixture'}
$voice.Voice=$english
$file=New-Object -ComObject SAPI.SpFileStream
$file.Open((Join-Path $directory 'speech.wav'),3,$false)
try {
    $voice.AudioOutputStream=$file
    $voice.Rate=-1
    $voice.Speak('<speak>This is a test of Persian subtitles.<silence msec="2000"/>The original English audio continues without any changes.<silence msec="2000"/>The weather in Portugal will be cool this weekend.<silence msec="2000"/>This sample is not a live news broadcast.<silence msec="3000"/></speak>',8) | Out-Null
} finally {
    $file.Close()
    [Runtime.InteropServices.Marshal]::ReleaseComObject($file) | Out-Null
    [Runtime.InteropServices.Marshal]::ReleaseComObject($voice) | Out-Null
}
$arguments=@('-hide_banner','-loglevel','warning','-re','-stream_loop','-1','-i','speech.wav','-f','lavfi','-i','testsrc2=size=480x270:rate=25','-c:v','libx264','-preset','ultrafast','-tune','zerolatency','-profile:v','baseline','-pix_fmt','yuv420p','-g','150','-keyint_min','150','-sc_threshold','0','-c:a','aac','-b:a','64k','-ar','48000','-ac','1','-f','hls','-hls_time','6','-hls_list_size','8','-hls_flags','delete_segments+program_date_time+omit_endlist','-hls_segment_filename','part%06d.ts','live.m3u8')
$process=Start-Process -FilePath (Resolve-Path -LiteralPath $Ffmpeg).Path -WorkingDirectory $directory -ArgumentList $arguments -WindowStyle Hidden -PassThru -RedirectStandardOutput (Join-Path $directory 'producer.log') -RedirectStandardError (Join-Path $directory 'producer-error.log')
"Owned QA fixture producer PID $($process.Id). Stop this process after testing. Not a news broadcast."
