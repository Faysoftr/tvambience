param(
    [Parameter(Mandatory = $true)]
    [string]$InputFile,
    [Parameter(Mandatory = $true)]
    [string]$OutputFile,
    [ValidateSet("video", "audio")]
    [string]$Type = "video"
)

if ($Type -eq "video") {
    # TV-ready muted 1080p H.264 loop (strips embedded audio track for 3-channel mixer)
    ffmpeg -y -i $InputFile `
        -an `
        -vf "scale=1920:1080:force_original_aspect_ratio=increase,crop=1920:1080,fps=30" `
        -c:v libx264 -preset slow -crf 21 -pix_fmt yuv420p -movflags +faststart `
        $OutputFile
} else {
    # Stereo AAC 160kbps loop
    ffmpeg -y -i $InputFile `
        -vn -c:a aac -b:a 160k -ac 2 -ar 44100 -movflags +faststart `
        $OutputFile
}
