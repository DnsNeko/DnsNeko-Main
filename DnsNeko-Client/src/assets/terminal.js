/**
 * Web Terminal
 *
 * 打开终端打印公告：
 * loadTerminalModal('announcement')
 *
 * 打开终端并打印帮助信息：
 * loadTerminalModal('help')
 * loadTerminalModal()
 *
 * 打开终端并自动执行命令（例如 Whois 查询）：
 * loadTerminalModal('command', 'whois example.os.kg')
 *
 * 内置命令：
 *   help                - 显示可用命令
 *   clear / cls         - 清屏
 *   exit                - 退出终端
 *   whois <域名>        - 调用本站 /api/public/whois/query 接口查询 Whois
 *   dns <类型> <域名>   - 通过 DoH（Cloudflare 1.1.1.1）查询 DNS 解析
 *
 * 快捷键：
 *   ↑ / ↓               - 切换历史输入
 */

/*--------------------------------以下为自定义配置项--------------------------------*/

// DoH(DNS over HTTPS) 解析端点
const DOH_ENDPOINT = 'https://cloudflare-dns.com/dns-query';
// Whois 查询 API 路径（自动拼接当前站点 origin）
const WHOIS_API_PATH = '/api/public/whois/query';
// dns 命令支持的记录类型
const DNS_SUPPORTED_TYPES = ['A', 'AAAA', 'CNAME', 'MX', 'TXT', 'NS', 'SOA', 'CAA', 'SRV', 'PTR'];

const TerminalConfig = {
    // 公告内容
    announcements: [
        "$ cat Announcement.txt",
        "<span>======================================</span>",
        "<span style='color:#fff;'>欢迎访问 DnsNeko !</span><span> o(*≧▽≦)ツ</span>",
        "<span style='color:#fff;'>输入 help 查看可用命令</span>",
        "<a href='https://www.dnsneko.com/agreement' style='color:#ffc952;' target='_blank'>User Agreement</a> - <a href='https://www.dnsneko.com/privacy' style='color:#47b8e0;' target='_blank'>Privacy Policy</a> - <a href='https://www.dnsneko.com/about' style='color:#A593E0' target='_blank'>About DnsNeko</a>",
        "<span>======================================</span>",
    ],

    // 帮助信息
    helpMessage: `Web Terminal [version 1.0], (C) DnsNeko.com</br>输入"help"查看可用命令。`,

    // 命令映射表
    commands: {
        'help': function(args) {
            return `<p style='color:lime'>help | clear | exit | whois &lt;domain&gt; | dns &lt;type&gt; &lt;domain&gt;</p>` +
                   `<span style='color:#94a3b8;'>whois example.os.kg / dns A example.com</span>` +
                   `<br>======================================`;
        },
        'clear': function(args) {
            this.clearScreen();
            return null;
        },
        'cls': function(args) {
            return this.commands['clear'](args);
        },
        'exit': function(args) {
            setTimeout(() => this.hideTerminal(), 800);
            return `<span style='color:lime;'>已退出终端，感谢使用！</span>`;
        },
        'whois': function(args) {
            return this.runWhoisCommand(args);
        },
        'dns': function(args) {
            return this.runDnsCommand(args);
        }
    }
};

/*--------------------------------HTML 转义工具--------------------------------*/

function escapeHtml(input) {
    if (input === null || input === undefined) return '';
    return String(input)
        .replace(/&/g, '&amp;')
        .replace(/</g, '&lt;')
        .replace(/>/g, '&gt;')
        .replace(/"/g, '&quot;')
        .replace(/'/g, '&#39;');
}

//下面为自定义函数，可在命令映射表中调用

// function ojava(args){
//     window.open('https://myblog.top/archives/topics/java', '_blank');
//     return `<span style='color:lime;'>前往专题：Java</span>`;
// }

/*--------------------------------以下为核心代码--------------------------------*/
 
// 终端模态框管理器 - 优化版本
class TerminalModalManager {
    constructor() {
        this.isInitialized = false;
        this.isPrinting = false;
        this.printTimeouts = [];
        this.isDragging = false;
        this.dragOffsetX = 0;
        this.dragOffsetY = 0;
        this.modalWidth = 0;
        this.modalHeight = 0;
        this.inputLine = null;
        this.hasDragged = false;
        this.initialLeft = 0;
        this.initialTop = 0;
        this.isMobile = this.detectMobile();
        this.commandHistory = [];
        this.historyIndex = -1;
        this.historyDraft = '';
        
        // 缓存DOM元素引用
        this.elements = {};
        
        // 从配置中加载数据
        this.announcements = TerminalConfig.announcements;
        this.helpMessage = TerminalConfig.helpMessage;
        this.commands = TerminalConfig.commands;
        
        // 将about命令直接写入TerminalModalManager中，不可配置
        this.commands['about'] = function(args) {
            return `Web Terminal [version 1.0], (C) DnsNeko.com`;
        }.bind(this);
        this.commands['ciallo'] = function(args) {
            return `Ciallo～(∠・ω< )⌒★`;
        }.bind(this);
        
        // 绑定命令中的this上下文
        Object.keys(this.commands).forEach(key => {
            if (typeof this.commands[key] === 'function' && key !== 'about' && key !== 'ciallo') {
                this.commands[key] = this.commands[key].bind(this);
            }
        });
    }

    // 设置帮助信息
    setHelpMessage(message) {
        this.helpMessage = message;
    }

    // 检测移动端设备
    detectMobile() {
        const userAgent = navigator.userAgent || navigator.vendor || window.opera;
        const mobileRegex = /android|webos|iphone|ipad|ipod|blackberry|iemobile|opera mini/i;
        return mobileRegex.test(userAgent) || window.innerWidth <= 768;
    }

    // 初始化终端模态框
    init() {
        if (this.isInitialized) return;
        this.loadStyles();
        this.createHTML();
        this.cacheElements();
        this.bindEvents();
        this.isInitialized = true;
    }

    // 加载CSS样式
    loadStyles() {
        if (document.getElementById('terminalStyles')) return;
        
        const terminalStyles = `
            /* 终端弹窗样式 */
            #terminalModal {
                position: fixed;
                top: 50%;
                left: 50%;
                transform: translate(-50%, -50%) scale(0.8);
                opacity: 0;
                z-index: 1000;
                width: 650px;
                height: 430px;
                border-radius: 20px;
                overflow: hidden;
                box-shadow: 0 20px 50px rgba(0, 0, 0, 0.5);
                transition: all 0.5s cubic-bezier(0.175, 0.885, 0.32, 1.275);
                pointer-events: none;
            }
            
            #terminalModal.active {
                transform: translate(-50%, -50%) scale(1);
                opacity: 1;
                pointer-events: auto;
            }
            
            .terminal-container {
                background-color: #1e1e1e;
                border-radius: 20px;
                overflow: hidden;
                height: 100%;
                display: flex;
                flex-direction: column;
            }
            
            .terminal-header {
                display: flex;
                align-items: center;
                padding: 10px 15px;
                background: linear-gradient(to right, #f5f5f5, #e8e8e8);
                cursor: move;
                user-select: none;
            }
            
            .terminal-buttons {
                display: flex;
                gap: 8px;
            }
            
            .terminal-button {
                width: 14px;
                height: 14px;
                border-radius: 50%;
                cursor: pointer;
                transition: all 0.2s ease;
                -webkit-tap-highlight-color: transparent;
                -webkit-touch-callout: none;
                -webkit-user-select: none;
                -khtml-user-select: none;
                -moz-user-select: none;
                -ms-user-select: none;
                user-select: none;
                outline: none;
                z-index: 1;
            }
            
            .close-btn {
                background-color: #ff5f57;
            }
            
            .close-btn:hover {
                background-color: #ff3b30;
            }
            
            .minimize-btn {
                background-color: #ffbd2e;
            }
            
            .minimize-btn:hover {
                background-color: #ffa800;
            }
            
            .maximize-btn {
                background-color: #28c940;
            }
            
            .maximize-btn:hover {
                background-color: #1db130;
            }
            
            .terminal-title {
                flex-grow: 1;
                text-align: center;
                color: #333;
                font-size: 15px;
                font-family: 'Ubuntu Mono', monospace;
                letter-spacing: 0.5px;
                margin-left: -10%;
            }
            
            .terminal-body {
                padding: 25px;
                background-color: #1a1a1a;
                text-align: left;
                position: relative;
                overflow: hidden;
                flex: 1;
                overflow-y: auto;
                height: 200px;
            }
            
            .terminal-content {
                color: #00ff9d;
                font-size: 18px;
                line-height: 1.6;
                white-space: pre-wrap;
            }
            
            .cursor {
                display: inline-block;
                width: 8px;
                height: 18px;
                background-color: #00ff9d;
                margin-left: 2px;
                animation: blink 1s infinite;
                vertical-align: middle;
            }
            
            @keyframes blink {
                0%, 100% { opacity: 1; }
                50% { opacity: 0; }
            }
            
            .terminal-footer {
                padding: 7px;
                border-top: 1px solid #333;
                display: flex;
                justify-content: center;
                align-items: center;
                background: linear-gradient(to right, #e8e8e8, #f5f5f5);
                min-height: 54px;
                box-sizing: border-box;
                flex-shrink: 0;
            }
            
            #overlay.active {
                opacity: 1;
                pointer-events: auto;
            }
            
            /* 响应式设计 */
            @media (max-width: 768px) {
                .terminal-body {
                    padding: 15px;
                    height: 200px;
                }
                
                .terminal-content {
                    font-size: 15px;
                }
                
                #terminalModal {
                    width: 500px;
                    max-width: 650px;
                    height: 350px;
                }
            }

            @media (max-width: 590px) {
                #terminalModal {
                    width: 95%;
                }
            }
            
            /* 滚动条样式 */
            .terminal-body::-webkit-scrollbar {
                width: 8px;
            }
            
            .terminal-body::-webkit-scrollbar-track {
                background: #1a1a1a;
            }
            
            .terminal-body::-webkit-scrollbar-thumb {
                background: #00ff9d;
                border-radius: 4px;
            }
            
            .terminal-body::-webkit-scrollbar-thumb:hover {
                background: #00c97a;
            }
            
            /* CloseBtn SVG 样式 */
            #CloseBtn {
                cursor: pointer;
                transition: all 0.3s ease;
                border-radius: 50%;
                padding: 1px;
                width: 37px !important;
                height: 37px !important;
                min-width: 37px;
                min-height: 37px;
                max-width: 37px;
                max-height: 37px;
                display: block;
                flex-shrink: 0;
                -webkit-tap-highlight-color: transparent;
                -webkit-touch-callout: none;
                -webkit-user-select: none;
                -khtml-user-select: none;
                -moz-user-select: none;
                -ms-user-select: none;
                user-select: none;
                box-sizing: border-box;
            }
            
            #CloseBtn:hover {
                background-color: rgba(255, 255, 255, 0.1);
                transform: scale(1.1);
            }
            
            #CloseBtn:active {
                transform: scale(0.95);
            }
            
            /* 确保 SVG 在所有环境下都正确显示 */
            #CloseBtn svg {
                width: 100% !important;
                height: 100% !important;
                display: block;
            }
            
            /* 防止外部 CSS 影响 */
            .terminal-footer * {
                box-sizing: border-box;
            }
            
            /* 确保在移动端也正常显示 */
            @media (max-width: 768px) {
                .terminal-footer {
                    min-height: 50px;
                    padding: 5px;
                }
                
                #CloseBtn {
                    width: 35px !important;
                    height: 35px !important;
                    min-width: 35px;
                    min-height: 35px;
                    max-width: 35px;
                    max-height: 35px;
                }
            }
        `;

        const styleElement = document.createElement('style');
        styleElement.id = 'terminalStyles';
        styleElement.textContent = terminalStyles;
        document.head.appendChild(styleElement);
    }

    // 创建HTML结构
    createHTML() {
        if (document.getElementById('terminalModal')) return;
        
        const terminalHTML = `
            <div id="terminalModal">
                <div class="terminal-container">
                    <div class="terminal-header" id="terminalHeader">
                        <div class="terminal-buttons">
                            <div class="terminal-button close-btn" id="closeBtn" title="关闭窗口"></div>
                            <div class="terminal-button minimize-btn" id="minimizeBtn" title="还原"></div>
                            <div class="terminal-button maximize-btn" id="maximizeBtn" title="全屏"></div>
                        </div>
                        <div class="terminal-title">Server@DnsNeko</div>
                    </div>
                    <div class="terminal-body">
                        <div class="terminal-content" id="terminalContent"></div>
                    </div>
                    <div class="terminal-footer">
                        <svg id="CloseBtn" fill="#000000" height="40" width="40" version="1.1" xmlns="http://www.w3.org/2000/svg" xmlns:xlink="http://www.w3.org/1999/xlink" 
         viewBox="0 0 512 512" xml:space="preserve" style="display: block; width: 40px; height: 40px;">
        <g>
            <g>
                <path style="color:#000000;" d="M256,0C114.842,0,0,114.842,0,256c0,141.157,114.842,256,256,256s256-114.843,256-256C512,114.842,397.158,0,256,0z
                     M232.727,116.364c0-12.853,10.42-23.273,23.273-23.273c12.853,0,23.273,10.42,23.273,23.273v99.739
                c0,12.853-10.42,23.273-23.273,23.273c-12.853,0-23.273-10.42-23.273-23.273V116.364z M256,418.909
                c-81.579,0-147.948-66.369-147.948-147.948c0-36.357,13.312-71.309,37.485-98.425c8.552-9.595,23.263-10.437,32.858-1.884
                c9.595,8.554,10.439,23.265,1.885,32.858c-16.561,18.578-25.682,42.532-25.682,67.451c0,55.912,45.489,101.402,101.402,101.402
                s101.402-45.49,101.402-101.402c-0.002-24.917-9.123-48.871-25.684-67.449c-8.553-9.595-7.708-24.306,1.887-32.86
                c9.593-8.552,24.305-7.709,32.86,1.887c24.169,27.114,37.482,62.067,37.483,98.42C403.948,352.54,337.579,418.909,256,418.909z"/>
            </g>
        </g>
        </svg>
                    </div>
                </div>
            </div>
            <div id="overlay"></div>
        `;

        const tempContainer = document.createElement('div');
        tempContainer.innerHTML = terminalHTML;
        
        while (tempContainer.firstChild) {
            document.body.appendChild(tempContainer.firstChild);
        }
    }

    // 缓存DOM元素引用
    cacheElements() {
        this.elements = {
            modal: document.getElementById('terminalModal'),
            overlay: document.getElementById('overlay'),
            content: document.getElementById('terminalContent'),
            closeBtn: document.getElementById('closeBtn'),
            minimizeBtn: document.getElementById('minimizeBtn'),
            maximizeBtn: document.getElementById('maximizeBtn'),
            header: document.getElementById('terminalHeader'),
            showBtn: document.getElementById('showTerminalBtn'),
            closeBtnSvg: document.getElementById('CloseBtn')
        };
    }

    // 绑定事件监听器
    bindEvents() {
        const { modal, overlay, closeBtn, minimizeBtn, maximizeBtn, header, showBtn, closeBtnSvg } = this.elements;
        
        // 使用事件委托优化性能
        if (showBtn) {
            showBtn.addEventListener('click', () => this.showTerminal());
        }
        
        // 确保所有必需的元素都存在
        if (!overlay || !closeBtn || !minimizeBtn || !maximizeBtn || !header) {
            console.warn('终端模态框元素未完全加载，某些功能可能不可用');
            return;
        }
        
        overlay.addEventListener('click', () => this.hideTerminal());
        closeBtn.addEventListener('click', () => this.hideTerminal());
        
        // 为底部的CloseBtn SVG添加点击事件
        if (closeBtnSvg) {
            closeBtnSvg.addEventListener('click', () => this.hideTerminal());
        }
        
        minimizeBtn.addEventListener('click', () => this.minimizeModal());
        maximizeBtn.addEventListener('click', () => this.maximizeModal());
        
        // 拖拽事件
        header.addEventListener('mousedown', (e) => this.startDrag(e));
        document.addEventListener('mousemove', (e) => this.handleDrag(e));
        document.addEventListener('mouseup', () => this.endDrag());
        
        // 点击聚焦
        const terminalBody = document.querySelector('.terminal-body');
        if (terminalBody) {
            terminalBody.addEventListener('mousedown', (e) => this.handleBodyClick(e));
        }
        
        // 窗口尺寸变化
        window.addEventListener('resize', () => this.handleResize());
    }

    // 清理所有定时器
    clearAllTimeouts() {
        this.printTimeouts.forEach(tid => clearTimeout(tid));
        this.printTimeouts.length = 0;
    }

    // 优化的打字机效果
    typeWriter(text, element, speed = 30, callback, ignorePrinting = false) {
        let i = 0;
        element.innerHTML = '';
        
        const type = () => {
            if (!ignorePrinting && !this.isPrinting) return;
            
            if (i < text.length) {
                if (text[i] === '<') {
                    const tagEnd = text.indexOf('>', i);
                    if (tagEnd !== -1) {
                        const tag = text.slice(i, tagEnd + 1);
                        if (/^<\/?[a-zA-Z][^>]*>$/.test(tag)) {
                            const tagNameMatch = tag.match(/^<([a-zA-Z0-9\-]+)/);
                            if (tagNameMatch) {
                                const tagName = tagNameMatch[1];
                                const closeTag = `</${tagName}>`;
                                const closeIdx = text.indexOf(closeTag, tagEnd + 1);
                                if (closeIdx !== -1) {
                                    const fullTag = text.slice(i, closeIdx + closeTag.length);
                                    element.innerHTML += fullTag;
                                    i = closeIdx + closeTag.length;
                                    this.printTimeouts.push(setTimeout(type, speed));
                                    return;
                                }
                            }
                        }
                        element.innerHTML += tag;
                        i = tagEnd + 1;
                    } else {
                        element.innerHTML += text.charAt(i);
                        i++;
                    }
                } else {
                    element.innerHTML += text.charAt(i);
                    i++;
                }
                this.printTimeouts.push(setTimeout(type, speed));
            } else {
                element.innerHTML += '<span class="cursor"></span>';
                if (callback) callback();
            }
        };
        
        type();
    }

    // 创建输入行
    createInputLine() {
        if (this.inputLine) {
            this.inputLine.remove();
        }
        
        this.historyIndex = -1;
        this.historyDraft = '';

        this.inputLine = document.createElement('div');
        this.inputLine.style.cssText = 'display:flex;align-items:center;margin-top:10px;';
        this.inputLine.innerHTML = `
            <span style="color:#00ff9d;">$</span> 
            <input id="terminalUserInput" type="text" 
                   style="background:#222;border:none;color:#00ff9d;font-size:18px;outline:none;width:100%;height:100%;margin-left:8px;padding:5px;" 
                   autocomplete="off" ${!this.isMobile ? 'autofocus' : ''} />
        `;
        
        this.elements.content.appendChild(this.inputLine);
        
        // 在非移动端使用 requestAnimationFrame 优化聚焦
        if (!this.isMobile) {
            requestAnimationFrame(() => {
                const input = document.getElementById('terminalUserInput');
                if (input) input.focus();
            });
        }
    }

    // 处理终端输出
    terminalOutput(text, callback) {
        const line = document.createElement('div');
        this.elements.content.insertBefore(line, this.inputLine);
        
        this.typeWriter(text, line, 10, () => {
            const cursor = line.querySelector('.cursor');
            if (cursor) cursor.remove();
            
            // 优化滚动性能
            const parent = this.elements.content.parentElement;
            parent.scrollTop = parent.scrollHeight;
            
            if (callback) callback();
        }, true);
    }

    // 处理用户输入
    handleUserInput() {
        const input = document.getElementById('terminalUserInput');
        if (!input) return;

        const handleKeyDown = (e) => {
            if (e.key === 'Enter') {
                const value = input.value.trim();
                input.value = '';
                this.historyIndex = -1;
                this.historyDraft = '';
                if (!value) return;
                this.pushCommandHistory(value);
                this.executeCommandLine(value);
            } else if (e.key === 'ArrowUp') {
                e.preventDefault();
                this.navigateHistory(-1, input);
            } else if (e.key === 'ArrowDown') {
                e.preventDefault();
                this.navigateHistory(1, input);
            }
        };

        input.addEventListener('keydown', handleKeyDown);
    }

    // 记录命令历史（跳过连续重复项）
    pushCommandHistory(line) {
        const trimmed = line.trim();
        if (!trimmed) return;
        const last = this.commandHistory[this.commandHistory.length - 1];
        if (last === trimmed) return;
        this.commandHistory.push(trimmed);
        if (this.commandHistory.length > 100) {
            this.commandHistory.shift();
        }
    }

    // 方向键切换历史输入（↑ 更早，↓ 更新）
    navigateHistory(direction, input) {
        const len = this.commandHistory.length;
        if (len === 0) return;

        if (direction === -1) {
            if (this.historyIndex === -1) {
                this.historyDraft = input.value;
                this.historyIndex = len - 1;
            } else if (this.historyIndex > 0) {
                this.historyIndex--;
            }
            input.value = this.commandHistory[this.historyIndex];
        } else {
            if (this.historyIndex === -1) return;
            if (this.historyIndex < len - 1) {
                this.historyIndex++;
                input.value = this.commandHistory[this.historyIndex];
            } else {
                this.historyIndex = -1;
                input.value = this.historyDraft;
            }
        }
    }

    // 清屏：保留输入行，移除其余输出
    clearScreen() {
        if (!this.elements.content) return;
        Array.from(this.elements.content.children).forEach((child) => {
            if (child !== this.inputLine) {
                child.remove();
            }
        });
        const parent = this.elements.content.parentElement;
        if (parent) parent.scrollTop = 0;
    }

    // 执行一行命令字符串（供 handleUserInput 与外部程序化调用复用）
    executeCommandLine(line) {
        if (!line) return;
        const userLine = document.createElement('div');
        userLine.innerHTML = `<span style='color:#00ff9d;'>$</span> <span>${escapeHtml(line)}</span>`;
        this.elements.content.insertBefore(userLine, this.inputLine);

        const parts = line.split(/\s+/);
        const commandName = (parts[0] || '').toLowerCase();
        const args = parts.slice(1);
        const command = this.commands[commandName];

        if (!command) {
            this.terminalOutput(`<span style='color:orange;'>未知命令：${escapeHtml(commandName)}</span>`);
            return;
        }

        let feedback;
        try {
            feedback = command(args);
        } catch (err) {
            this.terminalOutput(`<span style='color:#ff6b6b;'>命令执行异常：${escapeHtml(err && err.message || String(err))}</span>`);
            return;
        }

        if (feedback && typeof feedback.then === 'function') {
            const placeholder = document.createElement('div');
            placeholder.innerHTML = `<span style='color:#94a3b8;'>查询中... <span class='cursor'></span></span>`;
            this.elements.content.insertBefore(placeholder, this.inputLine);
            const parent = this.elements.content.parentElement;
            parent.scrollTop = parent.scrollHeight;
            feedback.then((result) => {
                placeholder.remove();
                this.terminalOutput(result == null ? '' : String(result));
            }).catch((err) => {
                placeholder.remove();
                const msg = err && err.message ? err.message : String(err);
                this.terminalOutput(`<span style='color:#ff6b6b;'>${escapeHtml(msg)}</span>`);
            });
        } else if (feedback != null) {
            this.terminalOutput(String(feedback));
        }
    }

    // ============== 内置命令实现 ==============

    // whois <domain>
    runWhoisCommand(args) {
        const domain = (args && args[0] || '').trim().toLowerCase();
        if (!domain) {
            return Promise.resolve(`<span style='color:orange;'>用法：</span><span>whois &lt;domain&gt;</span>`);
        }
        if (!/^[a-z0-9.\-]+$/.test(domain) || !domain.includes('.')) {
            return Promise.resolve(`<span style='color:#ff6b6b;'>域名格式不正确：${escapeHtml(domain)}</span>`);
        }
        const url = `${WHOIS_API_PATH}?domain=${encodeURIComponent(domain)}`;
        return fetch(url, { headers: { 'Accept': 'application/json' }, credentials: 'omit' })
            .then((resp) => resp.json().catch(() => ({ code: resp.status, message: resp.statusText })))
            .then((body) => {
                if (!body || body.code !== 200 || !body.data) {
                    const msg = body && body.message ? body.message : '查询失败';
                    return `<span style='color:#ff6b6b;'>Whois 查询失败：${escapeHtml(msg)}</span>`;
                }
                return this.formatWhoisOutput(body.data);
            })
            .catch((err) => {
                return `<span style='color:#ff6b6b;'>Whois 请求异常：${escapeHtml(err && err.message || String(err))}</span>`;
            });
    }

    formatWhoisOutput(data) {
        const rows = [];
        const push = (label, value, color) => {
            if (value === null || value === undefined || value === '') return;
            const c = color || '#fbbf24';
            rows.push(`<span style='color:#93c5fd;'>${label.padEnd(15, ' ')}</span>: <span style='color:${c};'>${escapeHtml(value)}</span>`);
        };
        push('Domain', data.domain, '#fde68a');
        push('Status', data.status, '#34d399');
        push('Contact Name', data.contactName);
        push('Country', data.contactCountry);
        push('Email', data.contactEmail);
        push('Links', data.contactLinks);
        if (Array.isArray(data.nameServers) && data.nameServers.length) {
            rows.push(`<span style='color:#93c5fd;'>${'Name Servers'.padEnd(15, ' ')}</span>:`);
            data.nameServers.forEach((ns) => {
                rows.push(`  <span style='color:#fbbf24;'>${escapeHtml(ns)}</span>`);
            });
        }
        push('Registered', data.registerTime);
        push('Expires', data.expireTime);
        const header = `<span style='color:#10b981;'>┌── Whois Result ──────────────────────</span>`;
        const footer = `<span style='color:#10b981;'>└──────────────────────────────────────</span>`;
        return [header, ...rows, footer].join('<br>');
    }

    // dns <type> <domain>
    runDnsCommand(args) {
        const list = args || [];
        let type = (list[0] || '').toUpperCase();
        let domain = (list[1] || '').trim().toLowerCase();
        if (!type) {
            return Promise.resolve(
                `<span style='color:orange;'>用法：</span><span>dns &lt;type&gt; &lt;domain&gt;</span><br>` +
                `<span style='color:#94a3b8;'>支持类型：${DNS_SUPPORTED_TYPES.join(', ')}</span>`
            );
        }
        // 兼容用户写法 dns example.com A
        if (!domain && type.includes('.')) {
            domain = type.toLowerCase();
            type = 'A';
        } else if (!domain) {
            return Promise.resolve(`<span style='color:orange;'>缺少域名参数</span>`);
        }
        if (!DNS_SUPPORTED_TYPES.includes(type)) {
            return Promise.resolve(`<span style='color:#ff6b6b;'>不支持的记录类型：${escapeHtml(type)}<br>支持：${DNS_SUPPORTED_TYPES.join(', ')}</span>`);
        }
        if (!/^[a-z0-9.\-_]+$/.test(domain) || !domain.includes('.')) {
            return Promise.resolve(`<span style='color:#ff6b6b;'>域名格式不正确：${escapeHtml(domain)}</span>`);
        }
        const url = `${DOH_ENDPOINT}?name=${encodeURIComponent(domain)}&type=${encodeURIComponent(type)}`;
        return fetch(url, { headers: { 'Accept': 'application/dns-json' } })
            .then((resp) => resp.json())
            .then((body) => this.formatDnsOutput(body, type, domain))
            .catch((err) => {
                return `<span style='color:#ff6b6b;'>DNS 查询失败：${escapeHtml(err && err.message || String(err))}</span>`;
            });
    }

    formatDnsOutput(body, type, domain) {
        if (!body) {
            return `<span style='color:#ff6b6b;'>DNS 响应为空</span>`;
        }
        const RCODE = { 0: 'NOERROR', 1: 'FORMERR', 2: 'SERVFAIL', 3: 'NXDOMAIN', 4: 'NOTIMP', 5: 'REFUSED' };
        const status = RCODE[body.Status] || `RCODE ${body.Status}`;
        const header = `<span style='color:#10b981;'>;; QUESTION:</span> <span style='color:#fde68a;'>${escapeHtml(domain)}</span> <span style='color:#93c5fd;'>${escapeHtml(type)}</span>`;
        const meta = `<span style='color:#94a3b8;'>;; status: ${escapeHtml(status)}, server: cloudflare-dns.com (DoH)</span>`;
        const answers = Array.isArray(body.Answer) ? body.Answer : [];
        const authorities = Array.isArray(body.Authority) ? body.Authority : [];
        const lines = [header, meta];
        if (!answers.length && !authorities.length) {
            lines.push(`<span style='color:#ff6b6b;'>;; 未找到相关记录</span>`);
            return lines.join('<br>');
        }
        const renderRecords = (sectionLabel, records, sectionColor) => {
            if (!records || !records.length) return;
            lines.push(`<span style='color:${sectionColor};'>;; ${sectionLabel}:</span>`);
            records.forEach((r) => {
                const name = escapeHtml(r.name || '');
                const ttl = escapeHtml(String(r.TTL == null ? '-' : r.TTL));
                const rtype = escapeHtml(this.dnsTypeName(r.type));
                const data = escapeHtml(r.data || '');
                lines.push(`<span style='color:#fde68a;'>${name}</span>  <span style='color:#94a3b8;'>${ttl}</span>  <span style='color:#93c5fd;'>${rtype}</span>  <span style='color:#fbbf24;'>${data}</span>`);
            });
        };
        renderRecords('ANSWER SECTION', answers, '#10b981');
        renderRecords('AUTHORITY SECTION', authorities, '#f59e0b');
        return lines.join('<br>');
    }

    dnsTypeName(typeNumber) {
        const map = { 1: 'A', 2: 'NS', 5: 'CNAME', 6: 'SOA', 12: 'PTR', 15: 'MX', 16: 'TXT', 28: 'AAAA', 33: 'SRV', 257: 'CAA' };
        return map[typeNumber] || `TYPE${typeNumber}`;
    }

    // 程序化执行命令：在终端打开后自动运行
    runCommandWhenReady(commandLine) {
        if (!commandLine) return;
        const tryRun = () => {
            if (this.isPrinting) {
                this.printTimeouts.push(setTimeout(tryRun, 120));
                return;
            }
            const input = document.getElementById('terminalUserInput');
            if (!input) {
                this.printTimeouts.push(setTimeout(tryRun, 120));
                return;
            }
            this.executeCommandLine(commandLine);
        };
        this.printTimeouts.push(setTimeout(tryRun, 120));
    }

    // 显示公告
    displayAnnouncements(index = 0) {
        if (!this.isPrinting) return;
        
        if (index < this.announcements.length) {
            const line = document.createElement('div');
            this.elements.content.appendChild(line);
            
            this.typeWriter(this.announcements[index], line, 5, () => {
                const cursor = line.querySelector('.cursor');
                if (cursor) cursor.remove();
                
                const parent = this.elements.content.parentElement;
                parent.scrollTop = parent.scrollHeight;
                
                this.printTimeouts.push(setTimeout(() => {
                    this.displayAnnouncements(index + 1);
                }, 100));
            });
        } else {
            this.isPrinting = false;
            this.createInputLine();
            this.handleUserInput();
        }
    }

    // 只显示帮助信息
    displayHelpOnly() {
        if (!this.isPrinting) return;
        
        const line = document.createElement('div');
        this.elements.content.appendChild(line);
        
        this.typeWriter(this.helpMessage, line, 10, () => {
            const cursor = line.querySelector('.cursor');
            if (cursor) cursor.remove();
            
            const parent = this.elements.content.parentElement;
            parent.scrollTop = parent.scrollHeight;
            
            this.isPrinting = false;
            this.createInputLine();
            this.handleUserInput();
        });
    }

    // 显示终端，支持模式参数
    showTerminal(mode = 'announcement', commandLine = '') {
        // 确保所有必需的元素都存在
        if (!this.elements.modal || !this.elements.overlay || !this.elements.content) {
            console.warn('终端模态框元素未完全加载，尝试重新初始化');
            this.init();
            // 重新尝试显示
            setTimeout(() => this.showTerminal(mode, commandLine), 100);
            return;
        }

        this.isPrinting = false;
        this.clearAllTimeouts();
        this.elements.content.innerHTML = '';
        this.isPrinting = true;

        // 重置拖拽状态，确保弹窗居中显示
        this.hasDragged = false;
        this.elements.modal.style.left = '';
        this.elements.modal.style.top = '';
        this.elements.modal.style.position = '';
        this.elements.modal.style.transform = 'translate(-50%, -50%) scale(1)';

        this.elements.modal.classList.add('active');
        this.elements.overlay.classList.add('active');

        // 根据模式显示不同内容
        if (mode === 'help') {
            this.displayHelpOnly();
        } else {
            this.displayAnnouncements();
        }

        // 公告/帮助打印结束后自动执行外部命令
        if (commandLine) {
            this.runCommandWhenReady(commandLine);
        }
    }

    // 隐藏终端
    hideTerminal() {
        this.isPrinting = false;
        this.clearAllTimeouts();
        
        this.elements.modal.classList.remove('active');
        this.elements.overlay.classList.remove('active');
        
        setTimeout(() => {
            document.body.style.overflow = 'auto';
        }, 500);
    }

    // 最小化模态框
    minimizeModal() {
        const { modal } = this.elements;
        modal.style.transition = 'all 0.5s cubic-bezier(0.175, 0.885, 0.32, 1.275)';
        modal.style.left = '';
        modal.style.top = '';
        modal.style.position = '';
        modal.style.transform = 'translate(-50%, -50%) scale(1)';
        this.hasDragged = false;
    }

    // 最大化模态框
    maximizeModal() {
        alert('终端宽度固定，不支持最大化');
    }

    // 开始拖拽
    startDrag(e) {
        this.isDragging = true;
        const rect = this.elements.modal.getBoundingClientRect();
        
        // 如果弹窗还没有被拖拽过（仍然使用transform居中），先设置固定位置
        if (!this.hasDragged) {
            const centerX = window.innerWidth / 2;
            const centerY = window.innerHeight / 2;
            const modalWidth = rect.width;
            const modalHeight = rect.height;
            
            this.elements.modal.style.transition = 'none';
            this.elements.modal.style.position = 'fixed';
            this.elements.modal.style.left = (centerX - modalWidth / 2) + 'px';
            this.elements.modal.style.top = (centerY - modalHeight / 2) + 'px';
            this.elements.modal.style.transform = 'scale(1)';
            
            // 重新获取位置信息
            const newRect = this.elements.modal.getBoundingClientRect();
            this.dragOffsetX = e.clientX - newRect.left;
            this.dragOffsetY = e.clientY - newRect.top;
        } else {
            this.dragOffsetX = e.clientX - rect.left;
            this.dragOffsetY = e.clientY - rect.top;
        }
        
        this.modalWidth = rect.width;
        this.modalHeight = rect.height;
        
        // 记录初始位置，用于后续计算
        this.initialLeft = rect.left;
        this.initialTop = rect.top;
        
        document.body.style.userSelect = 'none';
    }

    // 处理拖拽
    handleDrag(e) {
        if (!this.isDragging) return;
        
        e.preventDefault();
        const newLeft = e.clientX - this.dragOffsetX;
        const newTop = e.clientY - this.dragOffsetY;
        
        this.elements.modal.style.transition = 'none';
        this.elements.modal.style.position = 'fixed';
        this.elements.modal.style.left = newLeft + 'px';
        this.elements.modal.style.top = newTop + 'px';
        this.elements.modal.style.transform = 'scale(1)';
        
        // 标记已经开始拖拽，避免后续的transform干扰
        this.hasDragged = true;
    }

    // 结束拖拽
    endDrag() {
        if (!this.isDragging) return;
        
        this.isDragging = false;
        const winW = window.innerWidth;
        const winH = window.innerHeight;
        let left = parseFloat(this.elements.modal.style.left);
        let top = parseFloat(this.elements.modal.style.top);
        
        // 边界检查
        left = Math.max(0, Math.min(left, winW - this.modalWidth));
        top = Math.max(0, Math.min(top, winH - this.modalHeight));
        
        this.elements.modal.style.transition = 'all 0.3s cubic-bezier(0.4,0,0.2,1)';
        this.elements.modal.style.left = left + 'px';
        this.elements.modal.style.top = top + 'px';
        this.elements.modal.style.position = 'fixed';
        this.elements.modal.style.transform = 'scale(1)';
        document.body.style.userSelect = '';
    }

    // 处理点击事件
    handleBodyClick(e) {
        if (e.target.matches('button') || e.target.matches('input')) {
            return;
        }
        
        const input = document.getElementById('terminalUserInput');
        if (input) {
            input.focus();
            e.preventDefault();
        }
    }

    // 处理窗口尺寸变化
    handleResize() {
        const { modal } = this.elements;
        if (!modal.classList.contains('active')) return;
        
        const modalRect = modal.getBoundingClientRect();
        const winW = window.innerWidth;
        const winH = window.innerHeight;
        
        if (
            (modal.style.left && (modalRect.left < 0 || modalRect.right > winW)) ||
            (modal.style.top && (modalRect.top < 0 || modalRect.bottom > winH))
        ) {
            modal.style.transition = 'all 0.5s cubic-bezier(0.175, 0.885, 0.32, 1.275)';
            modal.style.left = '';
            modal.style.top = '';
            modal.style.position = '';
            modal.style.transform = 'translate(-50%, -50%) scale(1)';
            this.hasDragged = false;
        }
    }
}

// 全局终端管理器实例
const terminalManager = new TerminalModalManager();

function loadTerminalModal(mode = 'help', commandLine = '') {
    terminalManager.init();
    requestAnimationFrame(() => {
        setTimeout(() => {
            if (mode === 'help') {
                terminalManager.showTerminal('help', commandLine);
            } else if (mode === 'command') {
                // 默认在公告模式下执行命令
                terminalManager.showTerminal('announcement', commandLine);
            } else {
                terminalManager.showTerminal('announcement', commandLine);
            }
        }, 50);
    });
}

// 同时挂载到全局，兼容旧调用方式
if (typeof window !== 'undefined') {
    window.terminalManager = terminalManager;
    window.loadTerminalModal = loadTerminalModal;
}

export { terminalManager, loadTerminalModal };
export default loadTerminalModal;

