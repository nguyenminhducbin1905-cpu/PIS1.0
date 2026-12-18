<#
Phat hanh PIS len may chu (may ao). Chay o thu muc goc du an, tren laptop hoac PC (khong build tren may ao):
    .\deploy\release.ps1
Dieu kien:
  * HEAD co dung mot tag dang vX.Y.Z (vi du: git tag v0.1.0).
  * Khong co thay doi chua commit, hay file chua theo doi, trong phan dua vao image
    (frontend, backend, deploy, db/init, Dockerfile, .dockerignore).
  * Docker Desktop va pis_postgres (cho test) dang chay; "ssh pis" vao duoc may chu.
Tu dong: test backend, test va lint frontend, build image, chep image + compose + script len may chu bang scp,
roi chay deploy/remote-release.sh tren may chu (dump CSDL truoc khi doi ban).
Viet cho PowerShell 5.1: khong noi ong du lieu nhi phan giua hai lenh (5.1 lam hong), luu image ra file roi scp.
#>
param(
    [string]$SshHost = "pis"
)

$ErrorActionPreference = "Stop"
Set-Location (Split-Path -Parent $PSScriptRoot)

function Step([string]$text) {
    Write-Host ""
    Write-Host "== $text" -ForegroundColor Cyan
}

# PowerShell 5.1 khong tu dung khi lenh ngoai (git, docker, ssh...) loi: phai kiem tra ma thoat sau moi lenh.
function Assert-Ok([string]$what) {
    if ($LASTEXITCODE -ne 0) {
        throw "$what that bai (ma thoat $LASTEXITCODE). Dung phat hanh."
    }
}

Step "Kiem tra phien ban va ma nguon"
$tags = @(git tag --points-at HEAD | Where-Object { $_ -match '^v\d+\.\d+\.\d+(-[0-9A-Za-z.]+)?$' })
Assert-Ok "git tag"
if ($tags.Count -ne 1) {
    throw "HEAD can dung mot tag dang vX.Y.Z (dang co: '$($tags -join ', ')'). Vi du: git tag v0.1.0"
}
$version = $tags[0].Substring(1)
$dirty = @(git status --porcelain -- frontend backend deploy db/init Dockerfile .dockerignore)
Assert-Ok "git status"
if ($dirty.Count -gt 0) {
    $dirty | ForEach-Object { Write-Host "  $_" }
    throw "Con thay doi chua commit trong phan dua vao image. Commit hoac bo di truoc khi phat hanh."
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

Step "Build image pis:$version"
docker build -t "pis:$version" .
Assert-Ok "docker build"

Step "Luu image ra file"
$tar = Join-Path $env:TEMP "pis-$version.tar"
docker save -o $tar "pis:$version"
Assert-Ok "docker save"
Write-Host ("{0:N0} MB" -f ((Get-Item $tar).Length / 1MB))

Step "Chep len may chu ($SshHost)"
ssh $SshHost "mkdir -p pis/incoming"
Assert-Ok "ssh mkdir"
scp $tar deploy/docker-compose.prod.yml deploy/remote-release.sh db/init/01-init-schemas.sql "${SshHost}:pis/incoming/"
Assert-Ok "scp"

Step "Chay ban moi tren may chu"
ssh -t $SshHost "bash pis/incoming/remote-release.sh $version"
Assert-Ok "remote-release.sh"

Remove-Item $tar
Step "Da phat hanh v$version"
