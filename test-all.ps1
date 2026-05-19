$baseUrl = "http://localhost:8081/api/v1"

function Test-Api {
    param([string]$Name, [string]$Method, [string]$Url, [object]$Body = $null)

    Write-Host ""
    Write-Host "=== $Name ===" -ForegroundColor Cyan
    try {
        if ($Body) {
            $result = Invoke-RestMethod -Uri $Url -Method $Method -Body ($Body | ConvertTo-Json -Compress) -ContentType "application/json"
        } else {
            $result = Invoke-RestMethod -Uri $Url -Method $Method
        }
        Write-Host "code: $($result.code)" -ForegroundColor Green
        Write-Host "message: $($result.message)" -ForegroundColor Green
        if ($result.data) {
            Write-Host "data: $($result.data)" -ForegroundColor Yellow
        }
        return $result
    } catch {
        Write-Host "FAILED: $_" -ForegroundColor Red
        return $null
    }
}

Test-Api "Login" "Post" "$baseUrl/auth/login" @{username="admin"; password="123456"}

Test-Api "Customer List" "Get" "$baseUrl/customer/list"

Test-Api "Customer Detail" "Get" "$baseUrl/customer/1"

Test-Api "Tag List" "Get" "$baseUrl/tag/list"

Test-Api "Dashboard Stats" "Get" "$baseUrl/dashboard/stats"

Test-Api "AI Analyze" "Post" "$baseUrl/customer/ai/analyze/1"
