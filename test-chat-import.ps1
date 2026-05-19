$scriptDir = Split-Path -Parent $MyInvocation.MyCommand.Path
$testFile = Join-Path $scriptDir "test-chat.txt"

# 配置参数
$baseUrl = "http://localhost:8081"
$customerId = 1  # Zhang San的ID
$wechatId = "zhangsan_001"

Write-Host "========================================" -ForegroundColor Cyan
Write-Host "测试聊天记录导入和查询功能" -ForegroundColor Cyan
Write-Host "========================================" -ForegroundColor Cyan

# 1. 测试导入TXT文件
Write-Host ""
Write-Host "1. 测试导入TXT聊天记录 (客户ID: $customerId, 微信ID: $wechatId)" -ForegroundColor Yellow

$formData = @{
    file = Get-Item -Path $testFile
    customerId = $customerId
    wechatId = $wechatId
}

try {
    $response = Invoke-RestMethod -Uri "$baseUrl/api/v1/chat/import-txt" -Method Post -Form $formData -ErrorAction Stop

    if ($response.code -eq 200) {
        Write-Host "  导入成功！" -ForegroundColor Green
        Write-Host "  导入条数: $($response.data.importCount)" -ForegroundColor Cyan
        Write-Host "  客户ID: $($response.data.customerId)" -ForegroundColor Cyan
    } else {
        Write-Host "  导入失败: $($response.message)" -ForegroundColor Red
    }
} catch {
    Write-Host "  请求异常: $_" -ForegroundColor Red
}

# 2. 测试查询聊天记录
Write-Host ""
Write-Host "2. 测试查询聊天记录 (客户ID: $customerId)" -ForegroundColor Yellow

try {
    $response = Invoke-RestMethod -Uri "$baseUrl/api/v1/chat/list?customerId=$customerId" -Method Get -ErrorAction Stop

    if ($response.code -eq 200 -and $response.data -and $response.data.Count -gt 0) {
        Write-Host "  查询成功！" -ForegroundColor Green
        Write-Host "  查询到 $($response.data.Count) 条聊天记录" -ForegroundColor Cyan

        Write-Host ""
        Write-Host "  --- 聊天记录内容 ---" -ForegroundColor Magenta
        $i = 1
        foreach ($record in $response.data) {
            Write-Host "  [记录 $i]" -ForegroundColor Gray
            Write-Host "  ID: $($record.id)" -ForegroundColor Cyan
            Write-Host "  客户ID: $($record.customerId)" -ForegroundColor Cyan
            Write-Host "  内容:" -ForegroundColor Cyan
            Write-Host "  ---------------------"
            Write-Host "$($record.content)"
            Write-Host "  ---------------------"
            Write-Host ""
            $i++
        }
    } else {
        Write-Host "  查询失败或无数据" -ForegroundColor Red
    }
} catch {
    Write-Host "  请求异常: $_" -ForegroundColor Red
}

Write-Host ""
Write-Host "========================================" -ForegroundColor Green
Write-Host "测试完成！" -ForegroundColor Green
Write-Host "========================================" -ForegroundColor Green
