$ErrorActionPreference = 'Continue'
$ids = @('a8c1-3','aec1-3','34e1-3','c5f1-3','e302-3','c412-3','fc12-3','4132-3','9142-3','0052-3','b545-3','c655-3','b365-3','2c65-3','d775-3','2985-3','c795-3','a5a5-3','71b5-3','6db5-3','36e6-3','efe6-3','5ff6-3','fa07-3','7617-3','2327-3','2e27-3','ca37-3','c828-3','9738-3','2248-3','0e48-3','ad58-3')
New-Item -ItemType Directory -Force -Path scratch\design | Out-Null
foreach ($id in $ids) {
    $target = "scratch\design\$id.json"
    if ((Test-Path $target) -and ((Get-Item $target).Length -gt 2000)) { Write-Host "skip $id"; continue }
    $json = '{\"file_id\":\"2127319858712674304\",\"selected_layer_id\":\"' + $id + '\"}'
    Write-Host "fetch $id"
    for ($i = 1; $i -le 4; $i++) {
        cmd /c "calicat tools-call --name get_design_data --args $json > scratch\design\tmp-$id.json 2>&1"
        $len = 0
        if (Test-Path "scratch\design\tmp-$id.json") { $len = (Get-Item "scratch\design\tmp-$id.json").Length }
        if ($len -gt 2000) {
            Move-Item -Force "scratch\design\tmp-$id.json" $target
            Write-Host "  ok ($len bytes)"
            break
        }
        Write-Host "  retry $i [$len bytes]"
        Start-Sleep -Seconds 3
    }
}
Write-Host 'ALL DONE'
