<#
Phat hanh PIS len may chu (may ao). Chay o thu muc goc du an, tren laptop hoac PC (khong build tren may ao):
    .\deploy\release.ps1
Dieu kien:
  * HEAD co dung mot tag dang vX.Y.Z (vi du: git tag v0.1.0).
  * Khong co thay doi chua commit, hay file chua theo doi, trong phan dua vao image va len may chu
    (frontend, backend, worker, deploy, db/init, Dockerfile, .dockerignore).
  * deploy/backup/age-recipient.txt chua khoa CONG KHAI age (age1...), khong bao gio chua khoa rieng.
  * Docker Desktop va pis_postgres (cho test) dang chay; "ssh pis" vao duoc may chu.
Tu dong: test backend, test va lint frontend, test worker, build hai image (pis va pis-worker), chep image + compose
+ script + deploy/backup len may chu bang scp, roi chay deploy/remote-release.sh tren may chu (dump CSDL truoc khi doi
ban, cai backup, chay thu backup).
Viet cho PowerShell 5.1: khong noi ong du lieu nhi phan giua hai lenh (5.1 lam hong), luu image ra file roi scp.
#>
param(
    [string]$SshHost = "pis"
)

$ErrorActionPreference = "Stop"
. "$PSScriptRoot\common.ps1"
Set-Location (Split-Path -Parent $PSScriptRoot)

Step "Kiem tra phien ban va ma nguon"
$tags = @(git tag --points-at HEAD | Where-Object { $_ -match '^v\d+\.\d+\.\d+(-[0-9A-Za-z.]+)?$' })
Assert-Ok "git tag"
if ($tags.Count -ne 1) {
    throw "HEAD can dung mot tag dang vX.Y.Z (dang co: '$($tags -join ', ')'). Vi du: git tag v0.1.0"
}
$version = $tags[0].Substring(1)
$dirty = @(git status --porcelain -- frontend backend worker deploy db/init Dockerfile .dockerignore)
Assert-Ok "git status"
if ($dirty.Count -gt 0) {
    $dirty | ForEach-Object { Write-Host "  $_" }
    throw "Con thay doi chua commit trong phan dua vao image hoac len may chu. Commit hoac bo di truoc khi phat hanh."
}
$recipientFile = "deploy/backup/age-recipient.txt"
if (-not (Test-Path $recipientFile)) {
    throw "Chua co $recipientFile. Dan khoa cong khai age (age1pq1...) tu Bitwarden vao file nay (xem README, muc Backup)."
}
if (Select-String -Path $recipientFile -Pattern 'AGE-SECRET-KEY' -Quiet) {
    throw "NGUY HIEM: $recipientFile chua khoa RIENG age. Xoa ngay, tao cap khoa moi, va xoa khoa khoi lich su git."
}
$recipient = @(Get-Content $recipientFile | Where-Object { $_.Trim() -and -not $_.Trim().StartsWith("#") })
if ($recipient.Count -ne 1 -or $recipient[0].Trim() -notmatch '^age1[0-9a-z]+$') {
    throw "$recipientFile phai co dung mot dong khoa cong khai age (bat dau bang age1, khong co khoang trang)."
}
Write-Host "Phien ban: $version"

Step "Test backend"
Push-Location backend
try {
    .\mvnw.cmd -q test
    Assert-Ok "mvnw test"
} finally {
    Pop-Location
}

Step "Test va lint frontend"
Push-Location frontend
try {
    npm.cmd test
    Assert-Ok "npm test"
    npm.cmd run lint
    Assert-Ok "npm run lint"
} finally {
    Pop-Location
}

# Test worker chay ngay trong image, bang dung Python va cac thu vien da ghim: may phat hanh khong can cai Python.
Step "Test worker"
docker build --target test worker
Assert-Ok "test worker"

Step "Build image pis:$version va pis-worker:$version"
docker build -t "pis:$version" .
Assert-Ok "docker build pis"
docker build -t "pis-worker:$version" worker
Assert-Ok "docker build pis-worker"

$tar = Join-Path $env:TEMP "pis-$version.tar"
try {
    Step "Luu image ra file"
    docker save -o $tar "pis:$version" "pis-worker:$version"
    Assert-Ok "docker save"
    Write-Host ("{0:N0} MB" -f ((Get-Item $tar).Length / 1MB))

    Step "Chep len may chu ($SshHost)"
    ssh $SshHost "mkdir -p pis/incoming"
    Assert-Ok "ssh mkdir"
    scp -r $tar deploy/docker-compose.prod.yml deploy/remote-release.sh deploy/check-app-env.sh db/init/01-init-schemas.sql deploy/backup "${SshHost}:pis/incoming/"
    Assert-Ok "scp"

    Step "Chay ban moi tren may chu"
    ssh -t $SshHost "bash pis/incoming/remote-release.sh $version"
    Assert-Ok "remote-release.sh"
} finally {
    # Luon xoa file image tam (hon 200 MB tren o C), ke ca khi phat hanh hong giua chung.
    Remove-Item $tar -Force -ErrorAction SilentlyContinue
}
Step "Da phat hanh v$version"
