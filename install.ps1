# Installs the newest published version on the phone connected by USB. Its group and settings are kept.
$ErrorActionPreference = 'Stop'
$adb = 'D:\Android\Sdk\platform-tools\adb.exe'
if (-not (Test-Path $adb)) { $adb = (Get-Command adb).Source }

$phones = @(& $adb devices | Select-Object -Skip 1 | Where-Object { $_.Trim() })
if ($phones.Count -eq 0) { throw 'No phone found. Connect the cable and turn on USB debugging.' }
if ($phones -match 'unauthorized') { throw 'Tap Allow on the phone, then run this again.' }
if ($phones.Count -gt 1) { throw 'More than one phone is connected. Leave only one.' }

$code = (Select-String -Path "$PSScriptRoot\publish\latest.txt" -Pattern '^versionCode=(\d+)').Matches[0].Groups[1].Value
& $adb install -r "$PSScriptRoot\publish\OTPShare-$code.apk"
if ($LASTEXITCODE -ne 0) { throw 'The install failed. The reason is in the lines above.' }
Write-Host 'Installed. Open OTP Share on the phone.'
