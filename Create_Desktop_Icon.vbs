' Double-click ONCE: puts a "GrandStay" icon (hotel) on your Desktop. Clicking it starts the app.
Set sh = CreateObject("WScript.Shell")
Set fso = CreateObject("Scripting.FileSystemObject")
dir = fso.GetParentFolderName(WScript.ScriptFullName)
desktop = sh.SpecialFolders("Desktop")
Set lnk = sh.CreateShortcut(desktop & "\GrandStay.lnk")
lnk.TargetPath = "wscript.exe"
lnk.Arguments = Chr(34) & dir & "\GrandStay.vbs" & Chr(34)
lnk.WorkingDirectory = dir
lnk.IconLocation = dir & "\grandstay.ico"
lnk.Description = "GrandStay Hotel Management System"
lnk.Save
MsgBox "Done. The GrandStay icon is now on your Desktop.", 64, "GrandStay"
