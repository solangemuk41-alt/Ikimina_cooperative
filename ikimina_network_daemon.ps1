# IKIMINA Automated Network & Reverse Loopback Daemon
$adbPath = "C:\Users\ICT-LAB2\AppData\Local\Android\Sdk\platform-tools\adb.exe"
$port = 8888

function Get-LocalIP {
    $ip = (Get-NetIPAddress -AddressFamily IPv4 | Where-Object { 
        $_.IPAddress -notlike "127.*" -and 
        $_.IPAddress -notlike "169.254.*" -and 
        $_.InterfaceAlias -like "*Wi-Fi*" 
    } | Select-Object -First 1).IPAddress

    if (-not $ip) {
        $ip = (Get-NetIPAddress -AddressFamily IPv4 | Where-Object { 
            $_.IPAddress -notlike "127.*" -and 
            $_.IPAddress -notlike "169.254.*" 
        } | Select-Object -First 1).IPAddress
    }
    return $ip
}

# Setup UDP listener for app discovery
$udp = New-Object System.Net.Sockets.UdpClient($port)
$udp.Client.ReceiveTimeout = 1000

Write-Host "IKIMINA Network Daemon started."
Write-Host "Host Local IP: $(Get-LocalIP)"

while ($true) {
    try {
        # 1. Maintain ADB Reverse Loopback for all attached devices
        if (Test-Path $adbPath) {
            $devices = & $adbPath devices | Select-String "\bdevice\b" | ForEach-Object {
                $parts = $_.Line -split "\s+"
                if ($parts[0] -and $parts[1] -eq "device") { $parts[0] }
            }
            foreach ($dev in $devices) {
                & $adbPath -s $dev reverse tcp:8080 tcp:80 2>$null
            }
        }
    } catch {
        # ignore adb errors
    }

    try {
        # 2. Check for UDP broadcast discovery from Android app
        $remoteEP = New-Object System.Net.IPEndPoint([System.Net.IPAddress]::Any, 0)
        $data = $udp.Receive([ref]$remoteEP)
        $msg = [System.Text.Encoding]::ASCII.GetString($data)
        if ($msg -like "*IKIMINA_DISCOVER*") {
            $localIp = Get-LocalIP
            $resp = "IKIMINA_SERVER:http://$($localIp)/ikimina_api/public/index.php/"
            $respBytes = [System.Text.Encoding]::ASCII.GetBytes($resp)
            $udp.Send($respBytes, $respBytes.Length, $remoteEP) | Out-Null
            Write-Host "Responded to discovery from $($remoteEP.Address): $resp"
        }
    } catch [System.Net.Sockets.SocketException] {
        # Timeout on receive is normal, continue loop
    } catch {
        # Other socket error
    }

    Start-Sleep -Milliseconds 1500
}
