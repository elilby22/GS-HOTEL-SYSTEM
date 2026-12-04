param([string]$Root = '')

# One-time setup: creates a GrandStay shortcut on the Desktop that starts the app.
#
# The project folder comes from this script's own location ($PSScriptRoot), with the
# environment variable GS_ROOT set by the .bat as a fallback. It is never passed as a
# command line argument: a path that ends in a backslash arrives with a quote character
# stuck to it, and every path call then dies with "Illegal characters in path".
# Every path is built with [IO.Path]::Combine and every lookup uses -LiteralPath.

$ErrorActionPreference = 'Stop'

$shell  = $null
$root   = ''
$launch = ''
$icon   = ''
$desk   = ''
$lnk    = ''
$log    = ''

function Clean([string]$s) {
    if ([string]::IsNullOrEmpty($s)) { return '' }
    return ($s -replace '"', '').Trim().TrimEnd('\')
}

function Show-Box([string]$text, [int]$kind) {
    if ($null -eq $shell) {
        try { $script:shell = New-Object -ComObject WScript.Shell } catch { Write-Host $text; return }
    }
    [void]$script:shell.Popup($text, 0, 'GrandStay', $kind)
}

function Write-Log([string]$text) {
    try {
        if ([string]::IsNullOrEmpty($log)) { return }
        $head = "GrandStay desktop icon - " + (Get-Date).ToString('yyyy-MM-dd HH:mm:ss') + "`r`n"
        [IO.File]::AppendAllText($log, $head + $text + "`r`n`r`n", [Text.Encoding]::UTF8)
        Write-Host ("log written: " + $log)
    } catch { }
}

try {
    if (-not [string]::IsNullOrEmpty($PSScriptRoot)) {
        $root = [IO.Path]::GetDirectoryName($PSScriptRoot)
    }
    if ([string]::IsNullOrEmpty($root)) { $root = Clean $env:GS_ROOT }
    if ([string]::IsNullOrEmpty($root)) { $root = Clean $Root }
    $root = Clean $root

    if (-not [string]::IsNullOrEmpty($root)) {
        $log = [IO.Path]::Combine($root, 'GrandStay-Error.txt')
    } else {
        $log = [IO.Path]::Combine($env:TEMP, 'GrandStay-Error.txt')
    }
    Write-Host ("project folder : " + $root)

    $launch = [IO.Path]::Combine($root, 'launch.bat')
    $icon   = [IO.Path]::Combine($root, 'grandstay.ico')
    Write-Host ("launcher       : " + $launch)

    if (-not (Test-Path -LiteralPath $launch)) {
        Show-Box ("مش لاقي ملف launch.bat جوه فولدر GrandStay.`n`nالفولدر اللي جربت فيه:`n" + $root + "`n`nفك ضغط الملف في فولدر GrandStay نفسه وجرب تاني.") 16
        exit 1
    }

    $desk = Clean ([Environment]::GetFolderPath('Desktop'))
    if ([string]::IsNullOrEmpty($desk) -or -not [IO.Path]::IsPathRooted($desk)) {
        $desk = [IO.Path]::Combine($env:USERPROFILE, 'Desktop')
    }
    Write-Host ("desktop        : " + $desk)
    [void][IO.Directory]::CreateDirectory($desk)

    $lnk = [IO.Path]::Combine($desk, 'GrandStay.lnk')
    Write-Host ("shortcut       : " + $lnk)

    $shell = New-Object -ComObject WScript.Shell
    $sc = $shell.CreateShortcut($lnk)
    $sc.TargetPath       = [IO.Path]::Combine($env:SystemRoot, 'System32\cmd.exe')
    $sc.Arguments        = '/c ""' + $launch + '""'
    $sc.WorkingDirectory = $root
    $sc.WindowStyle      = 7
    $sc.Description      = 'GrandStay Hotel Management System'
    if (Test-Path -LiteralPath $icon) { $sc.IconLocation = $icon + ',0' }
    $sc.Save()
    Write-Host "shortcut saved"

    $java = Get-Command javaw -ErrorAction SilentlyContinue
    if ($null -eq $java) {
        Show-Box ("الأيقونة اتعملت على الديسكتوب، بس مش لاقي Java على الجهاز.`n`nشغّل run.bat الأول، ولو البرنامج فتح يبقى كل حاجة تمام والأيقونة هتشتغل.") 48
    } else {
        Show-Box ("تم ✅`n`nأيقونة GrandStay بقت على الديسكتوب.`nدوس عليها مرتين وهتفتح البرنامج على طول من غير run.bat.`n`nلو نقلت فولدر GrandStay مكان تاني، شغّل الملف ده تاني عشان الأيقونة تتظبط.") 64
    }
    exit 0
} catch {
    $err = $_.Exception
    $body  = "project folder : " + $root + "`r`n"
    $body += "launch.bat     : " + $launch + "`r`n"
    $body += "icon           : " + $icon + "`r`n"
    $body += "desktop        : " + $desk + "`r`n"
    $body += "shortcut       : " + $lnk + "`r`n"
    $body += "GS_ROOT        : " + $env:GS_ROOT + "`r`n"
    $body += "PSScriptRoot   : " + $PSScriptRoot + "`r`n"
    $body += "powershell     : " + $PSVersionTable.PSVersion.ToString() + "`r`n"
    $body += "windows        : " + [Environment]::OSVersion.VersionString + "`r`n"
    $body += "`r`n" + $err.ToString() + "`r`n"
    Write-Log $body

    $msg  = "معلش، الأيقونة ماعملتش.`n`n"
    $msg += "الفولدر: " + $root + "`n"
    $msg += "الخطأ: " + $err.Message + "`n`n"
    $msg += "ابعتلي الملف اللي اسمه GrandStay-Error.txt (جنب run.bat)."
    Write-Host $msg
    Show-Box $msg 16
    exit 1
}
