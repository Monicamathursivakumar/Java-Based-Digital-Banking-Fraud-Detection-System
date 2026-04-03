$url = "http://localhost:8080/api/test/send-test-email"

try {
    Write-Host "Sending test email request to: $url" -ForegroundColor Cyan
    $webClient = New-Object System.Net.WebClient
    $response = $webClient.DownloadString($url)
    
    Write-Host "✅ Test email sent successfully!" -ForegroundColor Green
    Write-Host "Response: $response" -ForegroundColor Green
} catch {
    Write-Host "❌ Error: $_" -ForegroundColor Red
}
