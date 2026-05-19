# API 接口测试脚本
# 使用方法: .\test-api.ps1

$baseUrl = "http://localhost:8081"

Write-Host "========================================" -ForegroundColor Cyan
Write-Host "CRM API 接口测试" -ForegroundColor Cyan
Write-Host "========================================" -ForegroundColor Cyan
Write-Host ""

# 测试 1: 健康检查
Write-Host "[测试 1] 健康检查" -ForegroundColor Yellow
try {
    $response = Invoke-RestMethod -Uri "$baseUrl/api/v1/health" -Method Get
    Write-Host "状态码: 200" -ForegroundColor Green
    Write-Host "响应: $($response | ConvertTo-Json -Depth 3)" -ForegroundColor Gray
} catch {
    Write-Host "请求失败: $($_.Exception.Message)" -ForegroundColor Red
}
Write-Host ""

# 测试 2: 登录
Write-Host "[测试 2] 用户登录" -ForegroundColor Yellow
$loginBody = @{
    username = "admin"
    password = "123456"
} | ConvertTo-Json

try {
    $response = Invoke-RestMethod -Uri "$baseUrl/api/v1/auth/login" -Method Post -Body $loginBody -ContentType "application/json"
    Write-Host "状态码: 200" -ForegroundColor Green
    Write-Host "响应: $($response | ConvertTo-Json -Depth 3)" -ForegroundColor Gray
} catch {
    Write-Host "请求失败: $($_.Exception.Message)" -ForegroundColor Red
}
Write-Host ""

# 测试 3: 查看客户列表
Write-Host "[测试 3] 客户列表" -ForegroundColor Yellow
try {
    $response = Invoke-RestMethod -Uri "$baseUrl/api/v1/customer/list" -Method Get
    Write-Host "状态码: 200" -ForegroundColor Green
    Write-Host "客户数量: $($response.Count)" -ForegroundColor Green
    Write-Host "响应: $($response | ConvertTo-Json -Depth 3)" -ForegroundColor Gray
} catch {
    Write-Host "请求失败: $($_.Exception.Message)" -ForegroundColor Red
}
Write-Host ""

# 测试 4: 企业微信同步（重点测试）
Write-Host "[测试 4] 企业微信同步" -ForegroundColor Yellow
Write-Host "调用: POST /api/v1/sync/wechat" -ForegroundColor Gray
try {
    $response = Invoke-RestMethod -Uri "$baseUrl/api/v1/sync/wechat" -Method Post
    Write-Host "状态码: 200" -ForegroundColor Green
    Write-Host "响应: $($response | ConvertTo-Json -Depth 3)" -ForegroundColor Gray
    if ($response.data.success -eq $true) {
        Write-Host "同步成功! 数量: $($response.data.count)" -ForegroundColor Green
    }
} catch {
    Write-Host "请求失败: $($_.Exception.Message)" -ForegroundColor Red
}
Write-Host ""

# 测试 5: 再次查看客户列表，验证同步结果
Write-Host "[测试 5] 验证同步结果 - 再次查看客户列表" -ForegroundColor Yellow
try {
    $response = Invoke-RestMethod -Uri "$baseUrl/api/v1/customer/list" -Method Get
    Write-Host "状态码: 200" -ForegroundColor Green
    Write-Host "客户总数: $($response.Count)" -ForegroundColor Green
    $testCustomers = $response | Where-Object { $_.name -like "测试客户*" }
    if ($testCustomers) {
        Write-Host "同步的测试客户:" -ForegroundColor Cyan
        $testCustomers | ForEach-Object {
            Write-Host "  - $($_.name) (union_id: $($_.unionId))" -ForegroundColor Gray
        }
    }
} catch {
    Write-Host "请求失败: $($_.Exception.Message)" -ForegroundColor Red
}
Write-Host ""

# 测试 6: 查看标签列表
Write-Host "[测试 6] 标签列表" -ForegroundColor Yellow
try {
    $response = Invoke-RestMethod -Uri "$baseUrl/api/v1/tag/list" -Method Get
    Write-Host "状态码: 200" -ForegroundColor Green
    Write-Host "标签数量: $($response.Count)" -ForegroundColor Green
} catch {
    Write-Host "请求失败: $($_.Exception.Message)" -ForegroundColor Red
}
Write-Host ""

# 测试 7: 查看仪表板统计
Write-Host "[测试 7] 仪表板统计" -ForegroundColor Yellow
try {
    $response = Invoke-RestMethod -Uri "$baseUrl/api/v1/dashboard/stats" -Method Get
    Write-Host "状态码: 200" -ForegroundColor Green
    Write-Host "响应: $($response | ConvertTo-Json -Depth 3)" -ForegroundColor Gray
} catch {
    Write-Host "请求失败: $($_.Exception.Message)" -ForegroundColor Red
}
Write-Host ""

Write-Host "========================================" -ForegroundColor Cyan
Write-Host "测试完成!" -ForegroundColor Cyan
Write-Host "========================================" -ForegroundColor Cyan
