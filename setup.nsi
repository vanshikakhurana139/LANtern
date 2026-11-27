; Builds LANtern-Setup.exe
Unicode true
SetCompressor /SOLID lzma
!include "MUI2.nsh"
Name "LANtern"
OutFile "${BUILD}/LANtern-Setup.exe"
InstallDir "$LOCALAPPDATA\Programs\LANtern"
RequestExecutionLevel user
!define MUI_ICON "lantern.ico"
!define MUI_UNICON "lantern.ico"
!define MUI_FINISHPAGE_RUN "$INSTDIR\LANtern.exe"
!insertmacro MUI_PAGE_WELCOME
!insertmacro MUI_PAGE_DIRECTORY
!insertmacro MUI_PAGE_INSTFILES
!insertmacro MUI_PAGE_FINISH
!insertmacro MUI_UNPAGE_CONFIRM
!insertmacro MUI_UNPAGE_INSTFILES
!insertmacro MUI_LANGUAGE "English"
!define UNKEY "Software\Microsoft\Windows\CurrentVersion\Uninstall\LANtern"

Section
  SetOutPath "$INSTDIR"
  File "${BUILD}/LANtern.exe"
  File "${BUILD}/LANtern.jar"
  File "lantern.ico"
  File /r "${BUILD}/runtime"
  WriteUninstaller "$INSTDIR\Uninstall.exe"
  CreateShortcut "$DESKTOP\LANtern.lnk" "$INSTDIR\LANtern.exe" "" "$INSTDIR\lantern.ico"
  CreateShortcut "$SMPROGRAMS\LANtern.lnk" "$INSTDIR\LANtern.exe" "" "$INSTDIR\lantern.ico"
  WriteRegStr HKCU "${UNKEY}" "DisplayName" "LANtern"
  WriteRegStr HKCU "${UNKEY}" "DisplayVersion" "1.0"
  WriteRegStr HKCU "${UNKEY}" "DisplayIcon" "$INSTDIR\lantern.ico"
  WriteRegStr HKCU "${UNKEY}" "UninstallString" '"$INSTDIR\Uninstall.exe"'
SectionEnd

Section "Uninstall"
  Delete "$DESKTOP\LANtern.lnk"
  Delete "$SMPROGRAMS\LANtern.lnk"
  Delete "$INSTDIR\LANtern.exe"
  Delete "$INSTDIR\LANtern.jar"
  Delete "$INSTDIR\lantern.ico"
  RMDir /r "$INSTDIR\runtime"
  Delete "$INSTDIR\Uninstall.exe"
  RMDir "$INSTDIR"
  DeleteRegKey HKCU "${UNKEY}"
SectionEnd
