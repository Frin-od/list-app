# AI 接口测试脚本
# 使用方法: .\test-ai-api.ps1

$baseUrl = "http://localhost:8081"
$endpoint = "/api/process"

Write-Host "========================================" -ForegroundColor Cyan
Write-Host "AI 接口测试脚本" -ForegroundColor Cyan
Write-Host "========================================" -ForegroundColor Cyan
Write-Host ""

# 测试 1: 基本功能测试
Write-Host "[测试 1] 基本功能测试" -ForegroundColor Yellow
Write-Host "请求: 如何提高私域运营效果？" -ForegroundColor Gray

$body1 = @{
    input_data = "如何提高私域运营效果？"
    options = @{
        temperature = 0.7
    }
} | ConvertTo-Json -Depth 3

try {
    $response1 = Invoke-WebRequest -Uri "$baseUrl$endpoint" -Method POST -ContentType "application/json; charset=utf-8" -Body ([System.Text.Encoding]::UTF8.GetBytes($body1)) -UseBasicParsing
    
    Write-Host "状态码: $($response1.StatusCode)" -ForegroundColor Green
    $content1 = $response1.Content | ConvertFrom-Json
    Write-Host "响应码: $($content1.code)" -ForegroundColor Green
    Write-Host "消息: $($content1.message)" -ForegroundColor Green
    
    if ($content1.data.result -and $content1.data.result.Length -gt 0) {
        Write-Host "AI 响应: 成功获取内容 (长度: $($content1.data.result.Length) 字符)" -ForegroundColor Green
    } else {
        Write-Host "AI 响应: 返回空内容，可能是 API Key 未配置或服务不可用" -ForegroundColor Red
    }
    Write-Host ""
} catch {
    Write-Host "请求失败: $($_.Exception.Message)" -ForegroundColor Red
    Write-Host ""
}

# 测试 2: 无选项参数测试
Write-Host "[测试 2] 无选项参数测试" -ForegroundColor Yellow
Write-Host "请求: 测试无选项情况" -ForegroundColor Gray

$body2 = @{
    input_data = "测试无选项情况"
} | ConvertTo-Json -Depth 3

try {
    $response2 = Invoke-WebRequest -Uri "$baseUrl$endpoint" -Method POST -ContentType "application/json; charset=utf-8" -Body ([System.Text.Encoding]::UTF8.GetBytes($body2)) -UseBasicParsing
    
    Write-Host "状态码: $($response2.StatusCode)" -ForegroundColor Green
    $content2 = $response2.Content | ConvertFrom-Json
    Write-Host "响应码: $($content2.code)" -ForegroundColor Green
    Write-Host ""
} catch {
    Write-Host "请求失败: $($_.Exception.Message)" -ForegroundColor Red
    Write-Host ""
}

# 测试 3: 健康检查
Write-Host "[测试 3] 健康检查" -ForegroundColor Yellow
try {
    $healthResponse = Invoke-WebRequest -Uri "$baseUrl/api/v1/health" -Method GET -UseBasicParsing
    Write-Host "健康检查: 正常" -ForegroundColor Green
    Write-Host ""
} catch {
    Write-Host "健康检查: 失败 - $($_.Exception.Message)" -ForegroundColor Red
    Write-Host ""
}

Write-Host "========================================" -ForegroundColor Cyan
Write-Host "测试完成" -ForegroundColor Cyan
Write-Host "========================================" -ForegroundColor Cyan
