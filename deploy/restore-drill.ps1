<#
Dien tap khoi phuc backup PIS tren laptop, CHI dung thong tin trong Bitwarden (khong dung gi tren may chu):
    .\deploy\restore-drill.ps1
Can: Docker Desktop dang chay; rclone va age:
    winget install Rclone.Rclone
    winget install --id FiloSottile.age
Lam gi: tai ban daily moi nhat tu B2 (khoa pis-restore, chi doc), giai ma bang khoa rieng age, nap vao mot container
Postgres tam (cung image voi ban that, khong mo cong nao), kiem tra, roi xoa container, file tam va khoa.
Khoa B2 va khoa age chi nam trong bien moi truong va mot file tam, bi xoa ngay khi xong.
Lap lai moi quy va ghi ket qua vao README (muc Backup, bang nhat ky dien tap).
#>
param(
    [string]$Bucket = "pis-backup-k7wcdjvs"
)

$ErrorActionPreference = "Stop"
. "$PSScriptRoot\common.ps1"

$container = "pis-drill"
$work = Join-Path $env:TEMP ("pis-drill-" + [Guid]::NewGuid().ToString("N"))

function Invoke-Sql([string]$sql) {
    $result = docker exec $container psql -U pis_user -d pis_db -tAc $sql
    Assert-Ok "psql"
    return ($result | Out-String).Trim()
}

New-Item -ItemType Directory -Path $work | Out-Null
try {
    Step "Kiem tra cong cu"
    foreach ($cmd in "docker", "rclone", "age") {
        if (-not (Get-Command $cmd -ErrorAction SilentlyContinue)) {
            throw "Thieu lenh $cmd (cach cai o dau script)."
        }
    }
    docker info --format "{{.ServerVersion}}" | Out-Null
    Assert-Ok "docker info (Docker Desktop chua chay?)"
    # Xoa container sot lai tu lan truoc (neu co). PowerShell 5.1 coi loi in ra cua lenh ngoai la ngoai le khi chuyen huong,
    # nen tam ha muc bao loi cho rieng dong nay.
    $ErrorActionPreference = "Continue"
    docker rm -f $container *> $null
    $ErrorActionPreference = "Stop"

    Step "Khoa B2 chi doc (Bitwarden: 'PIS - B2 key pis-restore')"
    $env:RCLONE_B2_ACCOUNT = Read-Host "keyID"
    $env:RCLONE_B2_KEY = Read-Secret "applicationKey (khong hien khi go)"
    $remote = ":b2:$Bucket/daily/"

    Step "Tim ban daily moi nhat tren B2"
    $names = @(rclone lsf $remote | Where-Object { $_ -match '^pis-\d{8}-\d{6}\.dump\.age$' } | Sort-Object -Descending)
    Assert-Ok "rclone lsf"
    if ($names.Count -eq 0) {
        throw "Khong co ban daily nao tren B2."
    }
    $name = $names[0]
    Write-Host "Ban moi nhat: $name ($($names.Count) ban daily dang hien tren B2)"

    Step "Tai ve"
    $encrypted = Join-Path $work $name
    rclone copyto "$remote$name" $encrypted
    Assert-Ok "rclone copyto"

    Step "Giai ma (Bitwarden: 'PIS - age backup key', dong AGE-SECRET-KEY-...)"
    $keyFile = Join-Path $work "age-key.txt"
    $dump = Join-Path $work "drill.dump"
    try {
        Set-Content -Path $keyFile -Value (Read-Secret "Khoa rieng age (khong hien khi go)").Trim() -Encoding Ascii
        age -d -i $keyFile -o $dump $encrypted
        Assert-Ok "age -d"
    } finally {
        Remove-Item $keyFile -Force -ErrorAction SilentlyContinue
    }

    Step "Khoi dong Postgres tam ($container, cung image voi ban that)"
    $password = [Guid]::NewGuid().ToString("N")
    docker run -d --name $container -e POSTGRES_USER=pis_user -e POSTGRES_DB=pis_db -e "POSTGRES_PASSWORD=$password" pgvector/pgvector:pg16 | Out-Null
    Assert-Ok "docker run"
    # Kiem qua TCP: luc khoi tao, Postgres tam chi nghe socket roi khoi dong lai; TCP san sang moi la ban that.
    $ready = $false
    for ($i = 0; $i -lt 60; $i++) {
        docker exec $container pg_isready -q -h 127.0.0.1 -U pis_user -d pis_db
        if ($LASTEXITCODE -eq 0) {
            $ready = $true
            break
        }
        Start-Sleep -Seconds 2
    }
    if (-not $ready) {
        throw "Postgres tam khong san sang sau 120 giay."
    }

    Step "Nap ban dump"
    docker cp $dump "${container}:/tmp/drill.dump"
    Assert-Ok "docker cp"
    docker exec $container pg_restore -U pis_user -d pis_db --no-owner --no-privileges --exit-on-error /tmp/drill.dump
    Assert-Ok "pg_restore"

    Step "Kiem tra"
    $tables = [int](Invoke-Sql "select count(*) from information_schema.tables where table_schema = 'core' and table_type = 'BASE TABLE'")
    $flyway = [int](Invoke-Sql "select coalesce(max(version::int), 0) from core.flyway_schema_history where success")
    $owners = [int](Invoke-Sql "select count(*) from core.app_user")
    Write-Host "Bang trong schema core: $tables (can tu 11)"
    Write-Host "Migration Flyway moi nhat: V$flyway (can tu V5)"
    Write-Host "Tai khoan chu: $owners (can dung 1)"
    $counts = Invoke-Sql "select (select count(*) from core.goal) || ' goal, ' || (select count(*) from core.project) || ' project, ' || (select count(*) from core.task) || ' task, ' || (select count(*) from core.tag) || ' tag, ' || (select count(*) from core.calendar_event) || ' su kien'"
    Write-Host "So dong: $counts (doi chieu voi app neu muon)"
    if ($tables -lt 11 -or $flyway -lt 5 -or $owners -ne 1) {
        throw "Ket qua khoi phuc KHONG DAT."
    }

    Step "DIEN TAP DAT"
    Write-Host ("Ghi vao README (bang nhat ky dien tap): | {0} | {1} | {2} | dat |" -f (Get-Date -Format "yyyy-MM-dd"), $name, $counts)
} finally {
    $ErrorActionPreference = "Continue"
    docker rm -f $container *> $null
    Remove-Item -Recurse -Force $work -ErrorAction SilentlyContinue
    Remove-Item Env:RCLONE_B2_ACCOUNT, Env:RCLONE_B2_KEY -ErrorAction SilentlyContinue
}
