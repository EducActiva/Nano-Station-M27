Add-Type -AssemblyName System.Windows.Forms
Add-Type -AssemblyName System.Drawing

$adbPath = "C:\adb\adb.exe"
$backupRoot = "C:\M27_Backups"
if (-not (Test-Path $backupRoot)) { New-Item -ItemType Directory -Path $backupRoot | Out-Null }

$form = New-Object System.Windows.Forms.Form
$form.Text = "Nano-Station M27 - Gestor Visual de Backup y Restauracion"
$form.Size = New-Object System.Drawing.Size(680, 520)
$form.StartPosition = "CenterScreen"
$form.BackColor = [System.Drawing.Color]::FromArgb(18, 22, 28)
$form.ForeColor = [System.Drawing.Color]::White
$form.FormBorderStyle = "FixedDialog"
$form.MaximizeBox = $false

$lblTitle = New-Object System.Windows.Forms.Label
$lblTitle.Text = "NANO-STATION M27 MANAGER"
$lblTitle.Font = New-Object System.Drawing.Font("Segoe UI", 16, [System.Drawing.FontStyle]::Bold)
$lblTitle.ForeColor = [System.Drawing.Color]::FromArgb(0, 229, 255)
$lblTitle.Location = New-Object System.Drawing.Point(20, 15)
$lblTitle.AutoSize = $true
$form.Controls.Add($lblTitle)

$lblSub = New-Object System.Windows.Forms.Label
$lblSub.Text = "Conecta la SJGAM M27 en Modo Recovery (Vol- + Power + USB-C)"
$lblSub.Font = New-Object System.Drawing.Font("Segoe UI", 9.5)
$lblSub.ForeColor = [System.Drawing.Color]::LightGray
$lblSub.Location = New-Object System.Drawing.Point(22, 48)
$lblSub.AutoSize = $true
$form.Controls.Add($lblSub)

$lblStatus = New-Object System.Windows.Forms.Label
$lblStatus.Text = "Estado: Esperando verificacion..."
$lblStatus.Font = New-Object System.Drawing.Font("Segoe UI", 10, [System.Drawing.FontStyle]::Bold)
$lblStatus.ForeColor = [System.Drawing.Color]::Gold
$lblStatus.Location = New-Object System.Drawing.Point(22, 78)
$lblStatus.AutoSize = $true
$form.Controls.Add($lblStatus)

$txtLog = New-Object System.Windows.Forms.TextBox
$txtLog.Multiline = $true
$txtLog.ScrollBars = "Vertical"
$txtLog.ReadOnly = $true
$txtLog.BackColor = [System.Drawing.Color]::FromArgb(10, 12, 15)
$txtLog.ForeColor = [System.Drawing.Color]::FromArgb(0, 230, 118)
$txtLog.Font = New-Object System.Drawing.Font("Consolas", 9.5)
$txtLog.Location = New-Object System.Drawing.Point(22, 230)
$txtLog.Size = New-Object System.Drawing.Size(620, 230)
$form.Controls.Add($txtLog)

function Write-Log($msg) {
    $ts = (Get-Date).ToString("HH:mm:ss")
    $txtLog.AppendText("[$ts] $msg`r`n")
    [System.Windows.Forms.Application]::DoEvents()
}

function Run-Adb($argsList) {
    if (-not (Test-Path $adbPath)) {
        Write-Log "ERROR: No se encuentra $adbPath"
        return ""
    }
    $pinfo = New-Object System.Diagnostics.ProcessStartInfo
    $pinfo.FileName = $adbPath
    $pinfo.Arguments = $argsList
    $pinfo.RedirectStandardOutput = $true
    $pinfo.RedirectStandardError = $true
    $pinfo.UseShellExecute = $false
    $pinfo.CreateNoWindow = $true
    $p = New-Object System.Diagnostics.Process
    $p.StartInfo = $pinfo
    $p.Start() | Out-Null
    $out = $p.StandardOutput.ReadToEnd()
    $err = $p.StandardError.ReadToEnd()
    $p.WaitForExit()
    return ($out + "`n" + $err).Trim()
}

$btnCheck = New-Object System.Windows.Forms.Button
$btnCheck.Text = "1. Comprobar Conexion M27"
$btnCheck.Location = New-Object System.Drawing.Point(22, 115)
$btnCheck.Size = New-Object System.Drawing.Size(195, 42)
$btnCheck.BackColor = [System.Drawing.Color]::FromArgb(38, 50, 56)
$btnCheck.FlatStyle = "Flat"
$btnCheck.Add_Click({
    Write-Log "Buscando consola por ADB..."
    $res = Run-Adb "devices"
    Write-Log $res
    if ($res -match "recovery" -or $res -match "device\b") {
        $lblStatus.Text = "Estado: CONSOLA DETECTADA Y LISTA"
        $lblStatus.ForeColor = [System.Drawing.Color]::FromArgb(0, 230, 118)
    } else {
        $lblStatus.Text = "Estado: NO DETECTADA (Entra en Vol- + Power)"
        $lblStatus.ForeColor = [System.Drawing.Color]::Tomato
    }
})
$form.Controls.Add($btnCheck)

$btnBackup = New-Object System.Windows.Forms.Button
$btnBackup.Text = "2. Hacer Backup Completo al PC"
$btnBackup.Location = New-Object System.Drawing.Point(232, 115)
$btnBackup.Size = New-Object System.Drawing.Size(205, 42)
$btnBackup.BackColor = [System.Drawing.Color]::FromArgb(0, 131, 143)
$btnBackup.FlatStyle = "Flat"
$btnBackup.Add_Click({
    $folderName = "Backup_" + (Get-Date).ToString("yyyy-MM-dd_HHmm")
    $destDir = Join-Path $backupRoot $folderName
    New-Item -ItemType Directory -Path $destDir | Out-Null
    Write-Log "Iniciando Backup Completo en $destDir..."
    Write-Log "Creando carpeta de respaldo en microSD..."
    Run-Adb "shell busybox mkdir -p /mnt/external_sd/Backup_eMMC_M27" | Out-Null
    Write-Log "Volcando particion USERDATA (Apps, Nano-Station y ajustes)..."
    Run-Adb "shell busybox dd if=/dev/block/platform/emmc/by-name/userdata of=/mnt/external_sd/Backup_eMMC_M27/userdata.img" | Out-Null
    Write-Log "Volcando particion SYSTEM..."
    Run-Adb "shell busybox dd if=/dev/block/platform/emmc/by-name/system of=/mnt/external_sd/Backup_eMMC_M27/system.img" | Out-Null
    Write-Log "Descargando imagenes y configuracion al PC (puede tardar 1-2 min)..."
    Run-Adb "pull /mnt/external_sd/Backup_eMMC_M27/userdata.img `"$destDir\userdata.img`"" | Out-Null
    Run-Adb "pull /mnt/external_sd/Backup_eMMC_M27/system.img `"$destDir\system.img`"" | Out-Null
    Run-Adb "pull /mnt/external_sd/m27_config.properties `"$destDir\m27_config.properties`"" | Out-Null
    if (Test-Path "C:\adb\m27frontend.apk") {
        Copy-Item "C:\adb\m27frontend.apk" "$destDir\m27frontend.apk" -Force
    }
    Write-Log "BACKUP COMPLETADO CON EXITO en: $destDir"
    [System.Windows.Forms.MessageBox]::Show("Backup guardado en:`n$destDir", "Backup Completado")
})
$form.Controls.Add($btnBackup)

$btnRestore = New-Object System.Windows.Forms.Button
$btnRestore.Text = "3. Restaurar Backup desde PC"
$btnRestore.Location = New-Object System.Drawing.Point(452, 115)
$btnRestore.Size = New-Object System.Drawing.Size(190, 42)
$btnRestore.BackColor = [System.Drawing.Color]::FromArgb(198, 40, 40)
$btnRestore.FlatStyle = "Flat"
$btnRestore.Add_Click({
    $fbd = New-Object System.Windows.Forms.FolderBrowserDialog
    $fbd.SelectedPath = $backupRoot
    $fbd.Description = "Selecciona la carpeta Backup_YYYY-MM-DD que quieres restaurar"
    if ($fbd.ShowDialog() -eq "OK") {
        $sel = $fbd.SelectedPath
        $uImg = Join-Path $sel "userdata.img"
        $sImg = Join-Path $sel "system.img"
        if (-not (Test-Path $uImg)) {
            Write-Log "ERROR: No se encontro userdata.img en $sel"
            return
        }
        $confirm = [System.Windows.Forms.MessageBox]::Show("Se va a restaurar el sistema desde:`n$sel`n`nContinuar?", "Confirmar Restauracion", "YesNo", "Warning")
        if ($confirm -eq "Yes") {
            Write-Log "Subiendo userdata.img a la microSD..."
            Run-Adb "push `"$uImg`" /mnt/external_sd/Backup_eMMC_M27/userdata.img" | Out-Null
            Write-Log "Flasheando particion USERDATA en eMMC..."
            Run-Adb "shell busybox dd if=/mnt/external_sd/Backup_eMMC_M27/userdata.img of=/dev/block/platform/emmc/by-name/userdata" | Out-Null
            if (Test-Path $sImg) {
                Write-Log "Subiendo y flasheando SYSTEM..."
                Run-Adb "push `"$sImg`" /mnt/external_sd/Backup_eMMC_M27/system.img" | Out-Null
                Run-Adb "shell busybox dd if=/mnt/external_sd/Backup_eMMC_M27/system.img of=/dev/block/platform/emmc/by-name/system" | Out-Null
            }
            Write-Log "RESTAURACION COMPLETADA. Desconecta el USB y reinicia la consola."
            [System.Windows.Forms.MessageBox]::Show("Restauracion finalizada. Desconecta el USB, apaga manteniendo Power 10s y enciende.", "Listo")
        }
    }
})
$form.Controls.Add($btnRestore)

$btnApk = New-Object System.Windows.Forms.Button
$btnApk.Text = "Reinstalar Solo Nano-Station APK (Rapido)"
$btnApk.Location = New-Object System.Drawing.Point(22, 170)
$btnApk.Size = New-Object System.Drawing.Size(620, 38)
$btnApk.BackColor = [System.Drawing.Color]::FromArgb(46, 125, 50)
$btnApk.FlatStyle = "Flat"
$btnApk.Add_Click({
    $ofd = New-Object System.Windows.Forms.OpenFileDialog
    $ofd.InitialDirectory = "C:\adb"
    $ofd.Filter = "Archivos APK (*.apk)|*.apk"
    if ($ofd.ShowDialog() -eq "OK") {
        $apk = $ofd.FileName
        Write-Log "Montando /data e instalando $($ofd.SafeFileName)..."
        Run-Adb "shell busybox mount /dev/block/platform/emmc/by-name/userdata /data" | Out-Null
        $res = Run-Adb "push `"$apk`" /data/app/m27frontend.apk"
        Write-Log $res
        Run-Adb "shell busybox chmod 755 /data/app/m27frontend.apk" | Out-Null
        Run-Adb "shell busybox chown 0:0 /data/app/m27frontend.apk" | Out-Null
        Write-Log "APK instalado correctamente."
    }
})
$form.Controls.Add($btnApk)

Write-Log "Gestor Nano-Station listo. Pulsa '1. Comprobar Conexion M27'."
[void]$form.ShowDialog()