param(
    [string]$Remote = 'https://github.com/elilby22/GS-HOTEL-SYSTEM.git',
    [switch]$Quiet
)

# Commits the project folder and pushes it to GitHub.
#
#   -Quiet  used after a build: no windows, no dialogs, nothing printed, and git is
#           never allowed to sit waiting for a password. Failures go to the log.
#   manual  used by Push-To-GitHub.bat: Arabic dialogs, and git may open the browser login.
#
# The folder comes from this script's own location, never from the command line.

$ErrorActionPreference = 'Stop'

$root = ''
if (-not [string]::IsNullOrEmpty($PSScriptRoot)) { $root = [IO.Path]::GetDirectoryName($PSScriptRoot) }
if ([string]::IsNullOrEmpty($root)) { $root = ($env:GS_ROOT -replace '"', '').Trim().TrimEnd('\') }
$log  = if ($root) { [IO.Path]::Combine($root, 'GrandStay-Error.txt') } else { [IO.Path]::Combine($env:TEMP, 'GrandStay-Error.txt') }

function Write-Log([string]$text) {
    try {
        $head = "GrandStay push - " + (Get-Date).ToString('yyyy-MM-dd HH:mm:ss') + "`r`n"
        [IO.File]::AppendAllText($log, $head + $text + "`r`n`r`n", [Text.Encoding]::UTF8)
    } catch { }
}

# Everything git says is kept in memory and only written to the log when
# something actually goes wrong, so a normal launch leaves no noise behind.
$script:trace = New-Object System.Collections.ArrayList

function Trace([string]$text) {
    if ($text) { [void]$script:trace.Add($text) }
}

function Flush-Trace {
    if ($script:trace.Count -eq 0) { return }
    try {
        $head = "GrandStay push - " + (Get-Date).ToString('yyyy-MM-dd HH:mm:ss') + "`r`n"
        [IO.File]::AppendAllText($log, $head + ($script:trace -join "`r`n`r`n") + "`r`n`r`n", [Text.Encoding]::UTF8)
    } catch { }
    $script:trace.Clear()
}

function Show-Box([string]$text, [int]$kind) {
    try {
        $sh = New-Object -ComObject WScript.Shell
        [void]$sh.Popup($text, 0, 'GrandStay', $kind)
    } catch {
        Write-Host $text
    }
}

function Notify([string]$text, [int]$kind, [string]$detail) {
    if ($Quiet -and $kind -eq 64) { $script:trace.Clear(); return }   # a quiet run that worked says nothing and logs nothing
    Flush-Trace
    Write-Log ($text + "`r`n" + $detail)
    if (-not $Quiet) {
        Write-Host $text
        Show-Box $text $kind
    }
}

# ---------- find git ----------
$gitExe = ''
$cmd = Get-Command git -ErrorAction SilentlyContinue
if ($null -ne $cmd) { $gitExe = $cmd.Source }
if ([string]::IsNullOrEmpty($gitExe)) {
    $tries = @()
    if ($env:ProgramFiles)         { $tries += [IO.Path]::Combine($env:ProgramFiles, 'Git\cmd\git.exe') }
    if (${env:ProgramFiles(x86)})  { $tries += [IO.Path]::Combine(${env:ProgramFiles(x86)}, 'Git\cmd\git.exe') }
    if ($env:LOCALAPPDATA)         { $tries += [IO.Path]::Combine($env:LOCALAPPDATA, 'Programs\Git\cmd\git.exe') }
    foreach ($t in $tries) { if (Test-Path -LiteralPath $t) { $gitExe = $t; break } }
}
if ([string]::IsNullOrEmpty($gitExe)) {
    # silent when it runs by itself: git is simply not installed, and writing that
    # into the log on every launch would bury the real problems
    if ($Quiet) { exit 2 }
    Notify "مش لاقي Git على الجهاز، فمش هينفع الرفع على GitHub.`n`nنزّل Git for Windows من git-scm.com وثبّته (Next و Next لحد الآخر)، وبعدها شغّل Push-To-GitHub.bat." 48 "git not found; PATH=$env:PATH"
    exit 2
}

function Git {
    # no param block on purpose: that way tokens like -c or --cached go straight to git
    $Cmd = @($args)
    $out = & $gitExe -C $root @Cmd 2>&1
    $code = $LASTEXITCODE
    $text = ($out | Out-String).Trim()
    if ($text) { Trace ("git " + ($Cmd -join ' ') + "`r`n" + $text) }
    return [pscustomobject]@{ Code = $code; Out = $text }
}

# Puts back files that exist on GitHub but not in the folder, so adopting the
# history already on GitHub never deletes anything from the repository.
function Restore-RemoteOnly {
    $tree = (Git ls-tree -r --name-only HEAD).Out
    if (-not $tree) { return }
    $missing = @()
    foreach ($rel in ($tree -split "`r?`n")) {
        if (-not $rel) { continue }
        $abs = [IO.Path]::Combine($root, ($rel -replace '/', '\'))
        if (-not (Test-Path -LiteralPath $abs)) { $missing += $rel }
    }
    if ($missing.Count -eq 0) { return }
    for ($i = 0; $i -lt $missing.Count; $i += 50) {
        $last = [Math]::Min($i + 49, $missing.Count - 1)
        $batch = @($missing[$i..$last])
        [void](Git checkout HEAD -- @batch)
    }
    Trace ("kept files that were only on GitHub: " + ($missing -join ', '))
}

# Stages everything and commits. Returns ok / nothing / fail.
function Commit-All {
    [void](Git add -A)
    if (-not (Git status --porcelain).Out) { return 'nothing' }
    $stamp = (Get-Date).ToString('yyyy-MM-dd HH:mm')
    $cargs = @('commit', '-m', ('تحديث تلقائي ' + $stamp))
    if ([string]::IsNullOrEmpty((Git config user.name).Out)) {
        $cargs = @('-c', 'user.name=GrandStay', '-c', 'user.email=ahmedelliby977@gmail.com') + $cargs
    } elseif ([string]::IsNullOrEmpty((Git config user.email).Out)) {
        $cargs = @('-c', 'user.email=ahmedelliby977@gmail.com') + $cargs
    }
    $c = Git @cargs
    if ($c.Code -ne 0) { return 'fail' }
    Trace "commit created"
    return 'ok'
}

try {
    if (-not $Quiet) {
        Write-Host ("project folder : " + $root)
        Write-Host ("git            : " + $gitExe)
    }

    if (-not $Quiet) {
        # manual run: git may open the browser login when GitHub asks who he is
        $env:GIT_TERMINAL_PROMPT = '1'
    } else {
        # automatic run: never wait for a password, fail and log instead
        $env:GIT_TERMINAL_PROMPT = '0'
        $env:GCM_INTERACTIVE = 'never'
    }

    # ---------- repository ----------
    $gitDir = [IO.Path]::Combine($root, '.git')
    if (-not (Test-Path -LiteralPath $gitDir)) {
        $r = Git init -b main
        if ($r.Code -ne 0) {
            # older git without -b
            $r2 = Git init
            if ($r2.Code -ne 0) { Notify "مش قادر أعمل مجلد git في فولدر المشروع.`n`n$($r2.Out)" 16 "git init failed"; exit 1 }
            [void](Git symbolic-ref HEAD refs/heads/main)
        }
        Trace "created a new repository"
    }

    # ---------- remote ----------
    $cur = Git remote get-url origin
    if ($cur.Code -ne 0) {
        $r = Git remote add origin $Remote
        if ($r.Code -ne 0) { Notify "مش قادر أضيف عنوان GitHub للمشروع.`n`n$($r.Out)" 16 "git remote add failed"; exit 1 }
        Trace ("remote added: " + $Remote)
    } elseif ($cur.Out -ne $Remote) {
        [void](Git remote set-url origin $Remote)
        Trace ("remote updated from " + $cur.Out + " to " + $Remote)
    }

    [void](Git config core.quotePath false)

    # ---------- which branch does GitHub use ----------
    $branch = 'main'
    $ls = Git ls-remote --symref origin HEAD
    if ($ls.Code -eq 0 -and $ls.Out -match 'ref:\s+refs/heads/(\S+)\s+HEAD') { $branch = $Matches[1] }
    if (-not $Quiet) { Write-Host ("branch         : " + $branch) }

    # ---------- first run: adopt the history already on GitHub instead of fighting it ----------
    if ((Git rev-parse --verify HEAD).Code -ne 0) {
        $f = Git fetch origin $branch
        if ($f.Code -eq 0 -and $f.Out -notmatch 'couldn.t find remote ref') {
            $reset = Git reset --mixed FETCH_HEAD
            if ($reset.Code -eq 0) {
                Trace ("adopted the history already on GitHub (" + $branch + ")")
                Restore-RemoteOnly
            }
        }
    }
    [void](Git branch -M $branch)

    # ---------- stop tracking anything secret or generated that got in before ----------
    foreach ($f in @('db.properties', 'GrandStay-Error.txt', 'sources.txt')) {
        if ((Git ls-files --error-unmatch $f).Code -eq 0) {
            [void](Git rm --cached --quiet --ignore-unmatch $f)
            Trace ("stopped tracking " + $f)
        }
    }
    if ((Git ls-files out).Out) {
        [void](Git rm -r --cached --quiet --ignore-unmatch out)
        Trace "stopped tracking out/"
    }

    # ---------- commit ----------
    $state = Commit-All
    if ($state -eq 'fail') {
        Notify "التغييرات اتسجلت بس الـ commit ماعملش.`n`nابعتلي الملف GrandStay-Error.txt جنب run.bat." 16 "git commit failed"
        exit 1
    }
    if ($state -eq 'nothing' -and (Git rev-parse --verify HEAD).Code -ne 0) {
        Notify "مفيش أي ملفات في الفولدر تتحفظ." 48 "nothing to commit, empty folder"
        exit 1
    }

    # ---------- push ----------
    $p = Git push -u origin $branch

    # GitHub moved on without us (a file uploaded from the website, another machine):
    # put our work on top of what is there and try once more. No file is lost.
    if ($p.Code -ne 0 -and $p.Out -match 'rejected|non-fast-forward|fetch first') {
        $f = Git fetch origin $branch
        if ($f.Code -eq 0) {
            $reset = Git reset --soft FETCH_HEAD
            if ($reset.Code -eq 0) {
                Trace ("GitHub had newer commits; putting this folder on top of them (" + $branch + ")")
                Restore-RemoteOnly
                if ((Commit-All) -eq 'fail') {
                    Notify "مش قادر أظبط التحديث مع اللي على GitHub.`n`nابعتلي الملف GrandStay-Error.txt جنب run.bat." 16 "commit after adopting remote failed"
                    exit 1
                }
                $p = Git push -u origin $branch
            }
        }
    }

    if ($p.Code -eq 0) {
        if ($p.Out -match 'Everything up-to-date') {
            Notify "مفيش جديد يترفع — المشروع على GitHub محدّث ✅`n`n$Remote" 64 "push ok (nothing new)"
        } else {
            Notify "تم ✅ التحديث اترفع على GitHub.`n`n$Remote" 64 "push ok"
        }
        exit 0
    }

    $o = $p.Out
    if ($o -match 'Authentication failed|could not read Username|terminal prompts disabled|Permission denied|403|Repository not found') {
        Notify "GitHub محتاج تسجيل دخول مرة واحدة.`n`nدوس مرتين على Push-To-GitHub.bat واختار تسجيل الدخول من المتصفح، وبعدها الرفع هيشتغل لوحده." 48 ("push needs credentials:`r`n" + $o)
        exit 3
    }
    if ($o -match 'rejected|non-fast-forward|fetch first') {
        Notify "الفرع اللي على GitHub فيه تغييرات مش موجودة عندك، فالرفع اترفض.`n`nشغّل Push-To-GitHub.bat من جديد، ولو المشكلة فضلت ابعتلي الملف GrandStay-Error.txt." 48 ("push rejected:`r`n" + $o)
        exit 4
    }
    if ($o -match 'Could not resolve host|unable to access|timed out|Connection') {
        Notify "مش قادر أوصل GitHub. اتأكد إن النت شغال وجرب تاني." 48 ("network problem:`r`n" + $o)
        exit 5
    }
    Notify "الرفع على GitHub ماعملش.`n`nالتفاصيل في الملف GrandStay-Error.txt جنب run.bat." 16 ("push failed:`r`n" + $o)
    exit 1
} catch {
    Notify ("الرفع على GitHub ماعملش.`n`nابعتلي الملف GrandStay-Error.txt جنب run.bat.") 16 ($_.Exception.ToString())
    exit 1
}
