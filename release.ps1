# Publishes a new version. Phones with OTP Share then show "Update app".
#   .\release.ps1 -Version 1.3 -Notes "Works with the new SMS wording."
param(
    [Parameter(Mandatory)][ValidatePattern('^[0-9]+(\.[0-9]+){1,2}$')][string]$Version,
    [Parameter(Mandatory)][ValidateLength(1, 300)][string]$Notes
)
$ErrorActionPreference = 'Stop'
Set-Location $PSScriptRoot
function Invoke-Step([string]$What, [scriptblock]$Do) {
    Write-Host "== $What"
    & $Do
    if ($LASTEXITCODE -ne 0) { throw "$What failed. Nothing new was published." }
}

$publish = Join-Path $PSScriptRoot 'publish'
if ((git branch --show-current) -ne 'main') { throw 'Switch to the main branch first: phones read updates from it.' }
if (-not (Select-String -Path gradle.properties -Pattern '^updateUrl=https://.+/$' -Quiet)) { throw 'updateUrl is missing in gradle.properties.' }
if (-not (Test-Path keystore.properties)) { throw 'keystore.properties is missing, so the app cannot be signed.' }
if (-not $env:GRADLE_USER_HOME -and (Test-Path 'D:\Android\gradle-home')) { $env:GRADLE_USER_HOME = 'D:\Android\gradle-home' }

$gradleFile = Join-Path $PSScriptRoot 'app\build.gradle'
$before = [IO.File]::ReadAllText($gradleFile)
$code = [int][regex]::Match($before, 'versionCode (\d+)').Groups[1].Value + 1
$after = $before -replace 'versionCode \d+', "versionCode $code" -replace "versionName '[^']+'", "versionName '$Version'"
$utf8 = New-Object Text.UTF8Encoding $false
[IO.File]::WriteAllText($gradleFile, $after, $utf8)
try {
    Invoke-Step "Test and build $Version ($code)" { .\gradlew.bat --no-daemon --console=plain -q testDebugUnitTest lintRelease assembleRelease }
} catch {
    [IO.File]::WriteAllText($gradleFile, $before, $utf8)
    throw
}

$apk = "$publish\OTPShare-$code.apk"
Copy-Item app\build\outputs\apk\release\app-release.apk $apk
$sha = (Get-FileHash $apk -Algorithm SHA256).Hash.ToLower()
$line = ($Notes -replace '\s+', ' ').Trim().Replace('\', '\\')
[IO.File]::WriteAllText("$publish\latest.txt", "versionCode=$code`nversionName=$Version`nsha256=$sha`nnotes=$line`n", $utf8)

Invoke-Step 'Collect the changes' { git add -A }
if (git ls-files | Select-String -Pattern '\.jks$|keystore\.properties$|local\.properties$') { throw 'A private signing file is about to be uploaded. Stopped.' }
Invoke-Step 'Save the release' { git commit -q -m "Release $Version" }
git push -q origin main
if ($LASTEXITCODE -ne 0) { throw 'The upload failed, so phones do not see this version yet. Check the internet, then run: git push origin main' }
Write-Host "Published $Version. Phones will see it within about 5 minutes of opening the app, or within a day."
