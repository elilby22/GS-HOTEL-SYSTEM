param(
    [ValidateSet('check', 'failed', 'run')][string]$Mode = 'check',
    [string]$Fx = '',
    [string]$Jar = 'lib\mysql-connector-j.jar'
)

# Helper for launch.bat. The project folder comes from this script's own location
# ($PSScriptRoot) with GS_ROOT from the .bat as a fallback, never from an argument.
# Paths are built with [IO.Path]::Combine and looked up with -LiteralPath.
#
# check  -> exit 0 when out\ is up to date, exit 1 when it has to be compiled again
# failed -> message box after a failed compile
# run    -> start the app and say so if it died straight away instead of doing nothing

$ErrorActionPreference = 'Stop'

function Clean([string]$s) {
    if ([string]::IsNullOrEmpty($s)) { return '' }
    return ($s -replace '"', '').Trim().TrimEnd('\')
}

function Show-Box([string]$text, [int]$kind) {
    try {
        $sh = New-Object -ComObject WScript.Shell
        [void]$sh.Popup($text, 0, 'GrandStay', $kind)
    } catch {
        Write-Host $text
    }
}

$root = ''
if (-not [string]::IsNullOrEmpty($PSScriptRoot)) { $root = [IO.Path]::GetDirectoryName($PSScriptRoot) }
if ([string]::IsNullOrEmpty($root)) { $root = Clean $env:GS_ROOT }
$root = Clean $root
$Fx   = Clean $Fx
$Jar  = Clean $Jar

function Write-Log([string]$text) {
    try {
        $log = [IO.Path]::Combine($root, 'GrandStay-Error.txt')
        $head = "GrandStay launcher - " + (Get-Date).ToString('yyyy-MM-dd HH:mm:ss') + "`r`n"
        [IO.File]::AppendAllText($log, $head + $text + "`r`n`r`n", [Text.Encoding]::UTF8)
    } catch { }
}

if ($Mode -eq 'failed') {
    Show-Box "البرنامج محتاج يتعمل له بناء (compile) وماحصلش.`n`nشغّل run.bat عشان تشوف رسالة الخطأ، وابعتلي صورة الشاشة." 16
    exit 1
}

if ($Mode -eq 'run') {
    $javaw = Get-Command javaw -ErrorAction SilentlyContinue
    if ($null -eq $javaw) {
        Show-Box "مش لاقي Java على الجهاز.`n`nشغّل run.bat عشان تشوف المشكلة، أو نزّل Java 25 وجرب تاني." 16
        exit 1
    }
    if ([string]::IsNullOrEmpty($Fx)) {
        Show-Box ("مسارات التشغيل ناقصة.`n`nاتأكد إن paths.bat فيه سطر FX=...`nالفولدر: " + $root) 16
        exit 1
    }
    $appArgs = '--module-path "' + $Fx + '" --add-modules javafx.controls,javafx.fxml -cp "out;' + $Jar + '" com.grandstay.App'
    try {
        $p = Start-Process -FilePath $javaw.Source -ArgumentList $appArgs -WorkingDirectory $root -PassThru
    } catch {
        Write-Log ("run failed`r`nroot: " + $root + "`r`nfx: " + $Fx + "`r`njar: " + $Jar + "`r`n" + $_.Exception.ToString())
        Show-Box ("البرنامج مافتحش.`n`nالفولدر: " + $root + "`nالخطأ: " + $_.Exception.Message + "`n`nابعتلي الملف GrandStay-Error.txt") 16
        exit 1
    }
    Start-Sleep -Seconds 4
    if ($p.HasExited) {
        Write-Log ("app exited right after start`r`nroot: " + $root + "`r`nfx: " + $Fx + "`r`njar: " + $Jar + "`r`nexit code: " + $p.ExitCode)
        Show-Box ("البرنامج قفل بعد ما فتح.`n`nالفولدر: " + $root + "`nكود الخروج: " + $p.ExitCode + "`n`nشغّل run.bat عشان تشوف رسالة الخطأ، وابعتلي صورة الشاشة.") 16
        exit 1
    }
    exit 0
}

# ---- check ----
$out      = [IO.Path]::Combine($root, 'out')
$appClass = [IO.Path]::Combine($out, 'com\grandstay\App.class')
if (-not (Test-Path -LiteralPath $appClass)) { exit 1 }

$srcDirs = @([IO.Path]::Combine($root, 'src\main\java'), [IO.Path]::Combine($root, 'src\main\resources'))
$newestSrc = Get-ChildItem -LiteralPath $srcDirs -Recurse -File -ErrorAction SilentlyContinue |
             Sort-Object LastWriteTime -Descending | Select-Object -First 1
$newestOut = Get-ChildItem -LiteralPath $out -Recurse -File -ErrorAction SilentlyContinue |
             Sort-Object LastWriteTime -Descending | Select-Object -First 1

if ($null -eq $newestSrc -or $null -eq $newestOut) { exit 1 }
if ($newestSrc.LastWriteTime -gt $newestOut.LastWriteTime) { exit 1 }
exit 0
