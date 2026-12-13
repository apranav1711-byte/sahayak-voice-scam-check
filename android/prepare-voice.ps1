$ErrorActionPreference = 'Stop'
$root = Join-Path $PSScriptRoot '../tools/whisper'
New-Item -ItemType Directory -Force -Path "$root/assets" | Out-Null
function Get-VoiceDependency($name,$url,$hash) {
    $file = Join-Path $root $name
    if (!(Test-Path -LiteralPath $file)) { Invoke-WebRequest $url -OutFile $file }
    if ((Get-FileHash $file).Hash -ne $hash) { throw "Checksum mismatch for $name" }
}
$base = 'https://github.com/k2-fsa/sherpa-onnx/releases/download'
Get-VoiceDependency sherpa.aar "$base/v1.12.20/sherpa-onnx-1.12.20.aar" 'E3905B1258B577D8D374DB798618602CEAAFF5805CBF9B356AB25267CD98144D'
Get-VoiceDependency tiny.tar.bz2 "$base/asr-models/sherpa-onnx-whisper-tiny.tar.bz2" 'C46116994E539AA165266D96B325252728429C12535EB9D8B6A2B10F129E66B1'
tar -xjf "$root/tiny.tar.bz2" -C $root
if ($LASTEXITCODE) { throw 'Model extraction failed' }
Copy-Item "$root/sherpa-onnx-whisper-tiny/tiny-*.int8.onnx","$root/sherpa-onnx-whisper-tiny/tiny-tokens.txt" -Destination "$root/assets"
