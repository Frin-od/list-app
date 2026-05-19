# Database Init/Check Script
# Usage: .\init-database.ps1 -Password "your_mysql_password"

param(
    [Parameter(Mandatory=$true)]
    [string]$Password,
    
    [string]$Username = "root",
    
    [string]$DbHost = "localhost"
)

$DbName = "crm_db"

Write-Host "========================================" -ForegroundColor Cyan
Write-Host "CRM Database Check/Init" -ForegroundColor Cyan
Write-Host "========================================" -ForegroundColor Cyan
Write-Host ""

# Step 1: Check if database exists
Write-Host "[1/3] Checking database..." -ForegroundColor Yellow
$dbExists = mysql -u $Username -p"$Password" -h $DbHost -e "SHOW DATABASES LIKE '$DbName';" 2>$null
if ($dbExists -like "*$DbName*") {
    Write-Host "  Database exists: $DbName" -ForegroundColor Green
    $needInit = $false
} else {
    Write-Host "  Database not found: $DbName" -ForegroundColor Yellow
    $needInit = $true
}

if ($needInit) {
    # Case 1: Database does not exist, run full init
    Write-Host ""
    Write-Host "[2/3] Running full initialization..." -ForegroundColor Yellow
    
    $sqlPath = "sql/init.sql"
    if (-not (Test-Path $sqlPath)) {
        Write-Host "  Error: SQL file not found: $sqlPath" -ForegroundColor Red
        exit 1
    }
    
    Get-Content $sqlPath -Encoding UTF8 | mysql -u $Username -p"$Password" -h $DbHost
    
    if ($LASTEXITCODE -eq 0) {
        Write-Host "  Initialization successful!" -ForegroundColor Green
    } else {
        Write-Host "  Initialization failed" -ForegroundColor Red
        exit 1
    }
} else {
    # Case 2: Database exists, check structure and data
    Write-Host ""
    Write-Host "[2/3] Checking database structure..." -ForegroundColor Yellow
    
    $issues = @()
    
    # Check required tables
    $requiredTables = @("sys_user", "customer", "tag", "customer_tag", "ai_process_record")
    $existingTables = mysql -u $Username -p"$Password" -h $DbHost -e "USE $DbName; SHOW TABLES;" 2>$null
    
    foreach ($table in $requiredTables) {
        if ($existingTables -like "*$table*") {
            Write-Host "  [OK] Table: $table" -ForegroundColor Green
        } else {
            Write-Host "  [MISSING] Table: $table" -ForegroundColor Red
            $issues += "Missing table: $table"
        }
    }
    
    # Check customer table fields
    Write-Host ""
    Write-Host "  Checking customer table fields..." -ForegroundColor Yellow
    $customerFields = mysql -u $Username -p"$Password" -h $DbHost -e "USE $DbName; DESCRIBE customer;" 2>$null
    
    $requiredFields = @("wx_external_userid", "union_id", "avatar_url")
    foreach ($field in $requiredFields) {
        if ($customerFields -like "*$field*") {
            Write-Host "    [OK] Field: $field" -ForegroundColor Green
        } else {
            Write-Host "    [MISSING] Field: $field" -ForegroundColor Red
            $issues += "customer table missing field: $field"
        }
    }
    
    # Check wx_external_userid unique index
    $indexes = mysql -u $Username -p"$Password" -h $DbHost -e "USE $DbName; SHOW INDEX FROM customer WHERE Column_name='wx_external_userid';" 2>$null
    if ($indexes -like "*wx_external_userid*") {
        Write-Host "    [OK] Index: wx_external_userid" -ForegroundColor Green
    } else {
        Write-Host "    [MISSING] Index: wx_external_userid" -ForegroundColor Yellow
        Write-Host "    Tip: Run sql/migrations/003_add_wx_external_userid_index.sql to add" -ForegroundColor Gray
    }
    
    # Check tag table fields
    Write-Host ""
    Write-Host "  Checking tag table fields..." -ForegroundColor Yellow
    $tagFields = mysql -u $Username -p"$Password" -h $DbHost -e "USE $DbName; DESCRIBE tag;" 2>$null
    if ($tagFields -like "*group_id*") {
        Write-Host "    [OK] Field: group_id" -ForegroundColor Green
    } else {
        Write-Host "    [MISSING] Field: group_id" -ForegroundColor Red
        $issues += "tag table missing field: group_id"
    }
    
    # Check data
    Write-Host ""
    Write-Host "  Checking data..." -ForegroundColor Yellow
    $userCount = mysql -u $Username -p"$Password" -h $DbHost -e "USE $DbName; SELECT COUNT(*) as cnt FROM sys_user;" 2>$null
    $customerCount = mysql -u $Username -p"$Password" -h $DbHost -e "USE $DbName; SELECT COUNT(*) as cnt FROM customer;" 2>$null
    $tagCount = mysql -u $Username -p"$Password" -h $DbHost -e "USE $DbName; SELECT COUNT(*) as cnt FROM tag;" 2>$null
    
    Write-Host "    Users: $userCount" -ForegroundColor Cyan
    Write-Host "    Customers: $customerCount" -ForegroundColor Cyan
    Write-Host "    Tags: $tagCount" -ForegroundColor Cyan
    
    if ($issues.Count -gt 0) {
        Write-Host ""
        Write-Host "Issues found:" -ForegroundColor Red
        foreach ($issue in $issues) {
            Write-Host "  - $issue" -ForegroundColor Red
        }
        Write-Host ""
        Write-Host "Suggestion: Drop database and re-init, or fix missing tables/fields manually" -ForegroundColor Yellow
        Write-Host "  Drop command: DROP DATABASE $DbName;" -ForegroundColor Gray
        exit 1
    } else {
        Write-Host ""
        Write-Host "  Database structure is healthy!" -ForegroundColor Green
    }
}

# Summary
Write-Host ""
Write-Host "========================================" -ForegroundColor Green
Write-Host "Database Ready!" -ForegroundColor Green
Write-Host "========================================" -ForegroundColor Green
Write-Host ""
Write-Host "Database: $DbName" -ForegroundColor Cyan
Write-Host "Default Accounts:" -ForegroundColor Cyan
Write-Host "  - admin / 123456" -ForegroundColor Gray
Write-Host "  - manager / 123456" -ForegroundColor Gray
Write-Host "  - specialist / 123456" -ForegroundColor Gray
