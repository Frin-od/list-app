# Hermes 浏览器工具使用指南

## 概述

Hermes Agent 提供了强大的浏览器自动化工具，可以控制浏览器进行网页操作、截图、数据提取等任务。

## 核心工具

### 1. browser_navigate - 导航到网页

**用途：** 打开指定的URL

**用法：**
```python
browser_navigate(url="https://www.example.com")
```

**参数：**
- `url` (必需): 要访问的网址

**返回：** 页面快照，包含所有可交互元素的引用ID

**示例：**
```python
# 打开Google
browser_navigate(url="https://www.google.com")

# 打开本地项目
browser_navigate(url="http://localhost:3000")
```

---

### 2. browser_snapshot - 获取页面快照

**用途：** 获取当前页面的文本表示和可交互元素

**用法：**
```python
# 紧凑模式（只显示可交互元素）
browser_snapshot(full=False)

# 完整模式（显示所有内容）
browser_snapshot(full=True)
```

**参数：**
- `full` (可选): 是否返回完整页面内容，默认False

**返回：** 
- 页面元素列表，每个元素有ref ID（如 `@e1`, `@e2`）
- 可用于后续的点击、输入操作

**示例：**
```python
# 获取页面快照
snapshot = browser_snapshot(full=True)

# 输出示例：
# - link "登录" [ref=e8]
# - combobox "搜索" [ref=e20]
# - button "提交" [ref=e17]
```

---

### 3. browser_click - 点击元素

**用途：** 点击页面上的元素

**用法：**
```python
browser_click(ref="@e8")
```

**参数：**
- `ref` (必需): 元素引用ID，从snapshot获取

**示例：**
```python
# 先获取快照
browser_snapshot()

# 点击登录按钮
browser_click(ref="@e8")

# 点击链接
browser_click(ref="@e11")
```

---

### 4. browser_type - 输入文本

**用途：** 在输入框中输入文本

**用法：**
```python
browser_type(ref="@e20", text="搜索内容")
```

**参数：**
- `ref` (必需): 输入框的引用ID
- `text` (必需): 要输入的文本

**特性：** 会先清空输入框，再输入新文本

**示例：**
```python
# 在搜索框输入
browser_type(ref="@e20", text="Hermes Agent")

# 在用户名输入框输入
browser_type(ref="@e5", text="admin@example.com")
```

---

### 5. browser_press - 按键操作

**用途：** 模拟键盘按键

**用法：**
```python
browser_press(key="Enter")
```

**常用按键：**
- `Enter` - 回车
- `Tab` - 切换焦点
- `Escape` - 取消
- `ArrowDown` / `ArrowUp` - 上下箭头
- `Backspace` - 退格
- `Delete` - 删除

**示例：**
```python
# 提交表单
browser_press(key="Enter")

# 切换到下一个输入框
browser_press(key="Tab")
```

---

### 6. browser_scroll - 滚动页面

**用途：** 上下滚动页面

**用法：**
```python
browser_scroll(direction="down")
browser_scroll(direction="up")
```

**参数：**
- `direction` (必需): "up" 或 "down"

**示例：**
```python
# 向下滚动查看更多内容
browser_scroll(direction="down")

# 向上滚动回到顶部
browser_scroll(direction="up")
```

---

### 7. browser_vision - 截图分析

**用途：** 截取当前页面截图并用AI分析

**用法：**
```python
browser_vision(question="这个页面显示了什么？")
```

**参数：**
- `question` (必需): 关于页面的问题

**返回：** 
- AI对页面的分析描述
- 截图文件路径

**示例：**
```python
# 分析页面内容
result = browser_vision(question="页面上有哪些错误信息？")

# 检查表单状态
result = browser_vision(question="表单填写正确吗？")

# 输出示例：
# {
#   "success": true,
#   "analysis": "页面显示了一个登录表单...",
#   "screenshot_path": "/home/user/.hermes/cache/screenshots/xxx.png"
# }
```

---

### 8. browser_console - 获取控制台输出

**用途：** 获取浏览器控制台的日志、错误信息

**用法：**
```python
# 获取控制台输出
browser_console(clear=False)

# 执行JavaScript并获取结果
browser_console(expression="document.title")
```

**参数：**
- `clear` (可选): 是否清空控制台
- `expression` (可选): 要执行的JavaScript表达式

**示例：**
```python
# 检查是否有JavaScript错误
errors = browser_console(clear=False)

# 获取页面标题
title = browser_console(expression="document.title")

# 获取所有链接数量
count = browser_console(expression="document.querySelectorAll('a').length")
```

---

### 9. browser_back - 后退

**用途：** 浏览器后退到上一页

**用法：**
```python
browser_back()
```

---

### 10. browser_get_images - 获取图片列表

**用途：** 获取当前页面所有图片的URL和alt文本

**用法：**
```python
browser_get_images()
```

**返回：** 图片列表，包含URL和描述

---

### 11. browser_cdp - Chrome DevTools Protocol

**用途：** 发送原始CDP命令，用于高级操作

**用法：**
```python
browser_cdp(method="Page.captureScreenshot", params={})
```

**注意：** 这是高级用法，通常不需要直接使用

---

## 典型工作流程

### 示例1：搜索并获取结果

```python
# 1. 打开Google
browser_navigate(url="https://www.google.com")

# 2. 获取页面快照，找到搜索框
snapshot = browser_snapshot()
# 假设搜索框是 @e20

# 3. 输入搜索内容
browser_type(ref="@e20", text="Python教程")

# 4. 按回车搜索
browser_press(key="Enter")

# 5. 等待页面加载，获取结果
browser_snapshot(full=True)
```

### 示例2：登录网站

```python
# 1. 打开登录页面
browser_navigate(url="https://example.com/login")

# 2. 找到用户名和密码输入框
browser_snapshot()

# 3. 输入用户名
browser_type(ref="@e5", text="admin@example.com")

# 4. 输入密码
browser_type(ref="@e7", text="password123")

# 5. 点击登录按钮
browser_click(ref="@e10")

# 6. 验证登录成功
browser_vision(question="登录成功了吗？")
```

### 示例3：提取页面数据

```python
# 1. 打开目标页面
browser_navigate(url="https://example.com/data")

# 2. 获取完整页面内容
content = browser_snapshot(full=True)

# 3. 用JavaScript提取特定数据
data = browser_console(expression="""
    Array.from(document.querySelectorAll('.item')).map(el => ({
        title: el.querySelector('h2').textContent,
        price: el.querySelector('.price').textContent
    }))
""")

# 4. 截图保存
browser_vision(question="提取的数据正确吗？")
```

### 示例4：处理弹窗和对话框

```python
# 1. 触发弹窗操作
browser_click(ref="@e15")

# 2. 检查是否有弹窗
browser_console(expression="window.confirm = () => true")

# 3. 或者使用CDP处理原生对话框
browser_cdp(method="Page.handleJavaScriptDialog", params={"accept": true})
```

---

## 最佳实践

### 1. 总是先获取快照
```python
# ❌ 错误：直接点击未知元素
browser_click(ref="@e1")

# ✅ 正确：先查看页面结构
browser_snapshot()
# 找到目标元素后再点击
browser_click(ref="@e8")
```

### 2. 等待页面加载
```python
# 导航后等待一下
browser_navigate(url="https://example.com")
# 可以用sleep或检查特定元素
import time
time.sleep(2)
```

### 3. 处理找不到元素的情况
```python
# 获取快照
snapshot = browser_snapshot()

# 检查元素是否存在
if "@e8" in str(snapshot):
    browser_click(ref="@e8")
else:
    print("元素未找到，可能页面还没加载完")
```

### 4. 使用vision验证操作结果
```python
# 执行操作
browser_click(ref="@submit")

# 验证结果
result = browser_vision(question="提交成功了吗？")
if "成功" in result["analysis"]:
    print("操作成功")
```

### 5. 截图保存证据
```python
# 重要操作后截图
result = browser_vision(question="当前页面状态")
screenshot_path = result["screenshot_path"]
print(f"截图已保存: {screenshot_path}")
```

---

## 常见问题

### Q1: 元素找不到怎么办？
A: 
1. 先用 `browser_snapshot(full=True)` 查看完整页面
2. 可能需要滚动页面：`browser_scroll(direction="down")`
3. 可能需要等待加载：`time.sleep(2)`

### Q2: 点击没反应怎么办？
A:
1. 检查元素是否可见（可能在视口外）
2. 尝试先滚动到元素位置
3. 使用 `browser_vision` 截图看看当前状态

### Q3: 输入框无法输入怎么办？
A:
1. 先点击输入框获取焦点：`browser_click(ref="@e5")`
2. 再输入文本：`browser_type(ref="@e5", text="内容")`
3. 或者先清空：`browser_press(key="Control+a")` 然后输入

### Q4: 页面加载太慢怎么办？
A:
1. 使用 `time.sleep(3)` 等待
2. 或者循环检查特定元素是否出现
3. 使用 `browser_console(expression="document.readyState")` 检查加载状态

### Q5: 如何处理iframe？
A:
1. 使用 `browser_cdp` 获取frame信息
2. 切换到特定frame执行操作
3. 参考CDP文档的Frame相关方法

---

## 高级技巧

### 1. 执行JavaScript
```python
# 直接执行JS
browser_console(expression="document.querySelector('#myButton').click()")

# 获取JS返回值
result = browser_console(expression="document.querySelectorAll('a').length")
```

### 2. 修改页面样式
```python
# 高亮元素
browser_console(expression="""
    document.querySelector('#target').style.border = '2px solid red'
""")
```

### 3. 模拟鼠标悬停
```python
# 使用CDP模拟hover
browser_cdp(method="Input.dispatchMouseEvent", params={
    "type": "mouseMoved",
    "x": 100,
    "y": 200
})
```

### 4. 截取特定区域
```python
# 使用CDP截取特定区域
browser_cdp(method="Page.captureScreenshot", params={
    "clip": {
        "x": 0,
        "y": 0,
        "width": 800,
        "height": 600,
        "scale": 1
    }
})
```

---

## 工具组合示例

### 完整的网页自动化脚本

```python
from hermes_tools import browser_navigate, browser_snapshot, browser_type, browser_click, browser_press, browser_vision
import time

def search_and_extract(query):
    """搜索并提取结果"""
    
    # 1. 打开Google
    browser_navigate(url="https://www.google.com")
    time.sleep(1)
    
    # 2. 输入搜索词
    browser_snapshot()
    browser_type(ref="@e20", text=query)
    browser_press(key="Enter")
    time.sleep(2)
    
    # 3. 获取搜索结果
    results = browser_snapshot(full=True)
    
    # 4. 截图保存
    browser_vision(question=f"搜索'{query}'的结果")
    
    return results

# 使用
results = search_and_extract("Python教程")
```

---

## 注意事项

1. **元素引用是动态的** - 每次页面刷新后，ref ID会变化
2. **先快照后操作** - 不要假设元素位置不变
3. **处理异步加载** - 现代网页很多内容是异步加载的
4. **尊重robots.txt** - 不要过度爬取网站
5. **注意隐私** - 不要在截图中暴露敏感信息

---

## 相关资源

- Chrome DevTools Protocol文档: https://chromedevtools.github.io/devtools-protocol/
- Hermes Agent文档: https://hermes-agent.nousresearch.com/docs
- 浏览器自动化最佳实践: https://www.selenium.dev/documentation/

---

*最后更新: 2026-06-10*
*适用于: Hermes Agent v2.x*
