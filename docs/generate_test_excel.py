# -*- coding: utf-8 -*-
"""
生成标签导入测试 Excel
包含：正常行、各种异常行、空名称行
"""
import openpyxl
from openpyxl.styles import Font, PatternFill, Alignment, Border, Side
import random
import os

# 生成随机颜色，格式 #RRGGBB
def random_color():
    return f"#{random.randint(0, 0xFFFFFF):06X}"

# 创建 workbook
wb = openpyxl.Workbook()
ws = wb.active
ws.title = "标签导入测试"

# 样式定义
header_font = Font(bold=True, color="FFFFFF", size=12)
header_fill = PatternFill(start_color="4472C4", end_color="4472C4", fill_type="solid")
normal_fill = PatternFill(start_color="D9E2F3", end_color="D9E2F3", fill_type="solid")
error_fill = PatternFill(start_color="FCE4D6", end_color="FCE4D6", fill_type="solid")
skip_fill = PatternFill(start_color="FFF2CC", end_color="FFF2CC", fill_type="solid")
border = Border(
    left=Side(style='thin'),
    right=Side(style='thin'),
    top=Side(style='thin'),
    bottom=Side(style='thin')
)
center = Alignment(horizontal='center', vertical='center')

# 标题行
headers = ["名称", "颜色号", "描述", "说明"]
for col, header in enumerate(headers, 1):
    cell = ws.cell(row=1, column=col, value=header)
    cell.font = header_font
    cell.fill = header_fill
    cell.alignment = center
    cell.border = border

# 设置列宽
ws.column_dimensions['A'].width = 20
ws.column_dimensions['B'].width = 15
ws.column_dimensions['C'].width = 30
ws.column_dimensions['D'].width = 25

# 测试数据
test_data = [
    # --- 正常行 ---
    ("VIP客户", "#FF5733", "高价值客户", "✓ 正常：标准颜色格式"),
    ("夜猫子", "#2E86AB", "深夜活跃客户", "✓ 正常"),
    ("比价敏感", random_color(), "对价格敏感", "✓ 正常：随机颜色"),

    # --- 异常：颜色格式错误 ---
    ("颜色错误1", "FF5733", "缺少#号", "✗ 异常：缺少 # 号"),
    ("颜色错误2", "#FF57", "位数不足", "✗ 异常：只有4位"),
    ("颜色错误3", "#GGGGGG", "非法字符G", "✗ 异常：包含G不是有效HEX"),
    ("颜色错误4", "红色", "文字颜色", "✗ 异常：不是十六进制"),
    ("颜色错误5", "#", "只有井号", "✗ 异常：只有 #"),
    ("颜色错误6", "", "空颜色", "✗ 异常：空颜色"),

    # --- 异常：名称问题 ---
    ("", "#FF5733", "空名称", "✗ 跳过：名称为空"),
    ("   ", "#FF5733", "空白名称", "✗ 跳过：名称全是空格"),
    ("", "", "空名称空颜色", "✗ 跳过：名称为空"),

    # --- 正常：描述可为空 ---
    ("沉默客户", "#90EE90", "", "✓ 正常：描述可为空"),
    ("新客户", "#87CEEB", None, "✓ 正常：描述为NULL"),

    # --- 边界测试 ---
    ("A", "#000000", "最短名称", "✓ 正常：单字符名称"),
    ("非常非常长的客户名称测试", "#FFFFFF", "超长名称", "✓ 正常：长名称"),
    ("颜色边界", "#000000", "黑色", "✓ 正常：黑色"),
    ("颜色边界2", "#FFFFFF", "白色", "✓ 正常：白色"),
]

# 写入数据
for row_idx, (name, color, desc, note) in enumerate(test_data, 2):
    # 选择样式
    if "跳过" in str(note):
        row_fill = skip_fill
    elif "✗" in str(note):
        row_fill = error_fill
    else:
        row_fill = normal_fill

    values = [name, color, desc if desc else "", note]
    for col, value in enumerate(values, 1):
        cell = ws.cell(row=row_idx, column=col, value=value)
        cell.fill = row_fill
        cell.border = border
        cell.alignment = Alignment(horizontal='left', vertical='center')

# 添加图例 sheet
ws_legend = wb.create_sheet("导入说明")
legend_data = [
    ("标签导入测试数据", ""),
    ("", ""),
    ("颜色格式要求", "^#[0-9A-F]{6}$"),
    ("", "如：#FF5733、#2E86AB、#90EE90"),
    ("", ""),
    ("正常行（绿色背景）", "可以正常导入"),
    ("异常行（橙色背景）", "颜色格式错误，将导入失败"),
    ("跳过行（黄色背景）", "名称为空，将被自动跳过"),
    ("", ""),
    ("说明", "实际导入时："),
    ("", "- 空名称行会被自动跳过，不会报错"),
    ("", "- 颜色格式错误会跳过该行或使用随机颜色"),
    ("", "- 系统会自动生成缺失的颜色"),
]
for row_idx, (col_a, col_b) in enumerate(legend_data, 1):
    ws_legend.cell(row=row_idx, column=1, value=col_a)
    ws_legend.cell(row=row_idx, column=2, value=col_b)

ws_legend.column_dimensions['A'].width = 25
ws_legend.column_dimensions['B'].width = 40

# 保存
output_path = os.path.join(os.path.dirname(__file__), "标签导入测试数据.xlsx")
wb.save(output_path)
print(f"Excel 文件已生成: {output_path}")
