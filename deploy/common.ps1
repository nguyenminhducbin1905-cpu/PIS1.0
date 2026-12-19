# Ham dung chung cho cac script PowerShell trong deploy/ (viet cho Windows PowerShell 5.1).
# Dung: . "$PSScriptRoot\common.ps1"

function Step([string]$text) {
    Write-Host ""
    Write-Host "== $text" -ForegroundColor Cyan
}

# PowerShell 5.1 khong tu dung khi lenh ngoai (git, docker, ssh, rclone...) loi: phai kiem tra ma thoat sau moi lenh.
function Assert-Ok([string]$what) {
    if ($LASTEXITCODE -ne 0) {
        throw "$what that bai (ma thoat $LASTEXITCODE)."
    }
}

# Doc mot bi mat tu ban phim ma khong hien len man hinh, tra ve chuoi thuong.
function Read-Secret([string]$prompt) {
    $secure = Read-Host $prompt -AsSecureString
    $ptr = [Runtime.InteropServices.Marshal]::SecureStringToBSTR($secure)
    try {
        return [Runtime.InteropServices.Marshal]::PtrToStringBSTR($ptr)
    } finally {
        [Runtime.InteropServices.Marshal]::ZeroFreeBSTR($ptr)
    }
}
