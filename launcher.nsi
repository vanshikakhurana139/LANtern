; Builds LANtern.exe, a tiny starter that runs the app with the bundled Java
Unicode true
Name "LANtern"
OutFile "${BUILD}/LANtern.exe"
Icon "lantern.ico"
SilentInstall silent
RequestExecutionLevel user
Section
  SetOutPath "$EXEDIR"
  IfFileExists "$EXEDIR\runtime\bin\javaw.exe" +3
    MessageBox MB_ICONSTOP "Java runtime is missing. Please reinstall LANtern."
    Abort
  Exec '"$EXEDIR\runtime\bin\javaw.exe" -jar "$EXEDIR\LANtern.jar"'
SectionEnd
