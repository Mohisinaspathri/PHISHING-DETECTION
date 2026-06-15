import com.sun.net.httpserver.*;
import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;

public class PhishWebServer {
    
    public static void main(String[] args) throws IOException {
        HttpServer server = HttpServer.create(new InetSocketAddress(8080), 0);
        
        server.createContext("/", new RootHandler());
        server.createContext("/analyze", new AnalyzeHandler());
        
        server.setExecutor(null);
        server.start();
        
        System.out.println("\n╔═══════════════════════════════════════════════════════════════╗");
        System.out.println("║   💀 PHISH DETECT - UNIVERSAL URL & QR ANALYZER 💀                   ║");
        System.out.println("║   🌐 http://localhost:8080                                     ║");
        System.out.println("║   ⚡ ANY QR: URL | Text | WiFi | vCard | Payment              ║");
        System.out.println("║   🔥 Upload Image OR Use Webcam                               ║");
        System.out.println("╚═══════════════════════════════════════════════════════════════╝\n");
    }
    
    static class RootHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            String html = getUniversalQRHTML();
            exchange.getResponseHeaders().set("Content-Type", "text/html; charset=UTF-8");
            exchange.sendResponseHeaders(200, html.getBytes(StandardCharsets.UTF_8).length);
            OutputStream os = exchange.getResponseBody();
            os.write(html.getBytes(StandardCharsets.UTF_8));
            os.close();
        }
    }
    
    static class AnalyzeHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            if ("POST".equals(exchange.getRequestMethod())) {
                InputStreamReader isr = new InputStreamReader(exchange.getRequestBody(), StandardCharsets.UTF_8);
                BufferedReader br = new BufferedReader(isr);
                String url = br.readLine();
                
                ByteArrayOutputStream baos = new ByteArrayOutputStream();
                PrintStream ps = new PrintStream(baos);
                PrintStream old = System.out;
                System.setOut(ps);
                
                try {
                    ThreatAnalyzer analyzer = new ThreatAnalyzer(url);
                    analyzer.loadThreatIntel();
                    analyzer.startAnalysis();
                } catch (Exception e) {
                    System.out.println("Error: " + e.getMessage());
                }
                
                System.setOut(old);
                String output = baos.toString();
                
                int riskScore = 0;
                for (String line : output.split("\n")) {
                    if (line.contains("Risk Score:")) {
                        String num = line.replaceAll("[^0-9]", "");
                        if (!num.isEmpty()) riskScore = Integer.parseInt(num);
                    }
                }
                
                String findings = "";
                for (String line : output.split("\n")) {
                    if (line.contains("Warning:")) {
                        findings += line.trim() + "\n";
                    }
                }
                
                String verdict = "";
                if (riskScore == 0) verdict = "SAFE";
                else if (riskScore <= 2) verdict = "OBSERVE";
                else if (riskScore <= 5) verdict = "SUSPICIOUS";
                else verdict = "HIGH RISK";
                
                String jsonResponse = "{\"score\":" + riskScore + ",\"output\":\"" + escapeJson(output) + "\",\"findings\":\"" + escapeJson(findings) + "\",\"verdict\":\"" + verdict + "\"}";
                
                exchange.getResponseHeaders().set("Content-Type", "application/json");
                exchange.sendResponseHeaders(200, jsonResponse.getBytes(StandardCharsets.UTF_8).length);
                OutputStream os = exchange.getResponseBody();
                os.write(jsonResponse.getBytes(StandardCharsets.UTF_8));
                os.close();
            }
        }
        
        private String escapeJson(String s) {
            return s.replace("\\", "\\\\")
                    .replace("\"", "\\\"")
                    .replace("\n", "\\n")
                    .replace("\r", "\\r");
        }
    }
    
    private static String getUniversalQRHTML() {
        return "<!DOCTYPE html>\n" +
        "<html lang=\"en\">\n" +
        "<head>\n" +
        "    <meta charset=\"UTF-8\">\n" +
        "    <meta name=\"viewport\" content=\"width=device-width, initial-scale=1.0\">\n" +
        "    <title>💀 PHISH DETECT | UNIVERSAL QR ANALYZER 💀</title>\n" +
        "    <script src=\"https://cdn.jsdelivr.net/npm/chart.js@4.4.0/dist/chart.umd.min.js\"></script>\n" +
        "    <script src=\"https://cdn.jsdelivr.net/npm/html2pdf.js@0.10.1/dist/html2pdf.bundle.min.js\"></script>\n" +
        "    <script src=\"https://unpkg.com/html5-qrcode@2.3.8/html5-qrcode.min.js\"></script>\n" +
        "    <script src=\"https://cdn.jsdelivr.net/npm/jsqr@1.4.0/dist/jsQR.min.js\"></script>\n" +
        "    <style>\n" +
        "        * { margin: 0; padding: 0; box-sizing: border-box; cursor: crosshair; }\n" +
        "        body { background: #000; font-family: 'Courier New', monospace; overflow-x: hidden; color: #ff0033; }\n" +
        "        .danger-bg { position: fixed; top: 0; left: 0; width: 100%; height: 100%; z-index: 0; background: radial-gradient(circle at 50% 50%, #1a0000 0%, #000000 100%); animation: pulseRed 4s ease-in-out infinite; }\n" +
        "        @keyframes pulseRed { 0%, 100% { background: radial-gradient(circle at 50% 50%, #1a0000 0%, #000000 100%); } 50% { background: radial-gradient(circle at 50% 50%, #2a0000 0%, #000000 100%); } }\n" +
        "        .scanlines { position: fixed; top: 0; left: 0; width: 100%; height: 100%; pointer-events: none; background: repeating-linear-gradient(0deg, rgba(0,0,0,0.7) 0px, rgba(0,0,0,0.7) 2px, transparent 2px, transparent 6px); z-index: 1; animation: scanMove 8s linear infinite; }\n" +
        "        @keyframes scanMove { 0% { transform: translateY(0); } 100% { transform: translateY(100%); } }\n" +
        "        .vhs-glitch { position: fixed; top: 0; left: 0; width: 100%; height: 100%; pointer-events: none; z-index: 2; background: linear-gradient(90deg, rgba(255,0,0,0.1) 0%, rgba(0,255,0,0.05) 50%, rgba(255,0,0,0.1) 100%); animation: glitchFlicker 0.15s infinite; }\n" +
        "        @keyframes glitchFlicker { 0%, 100% { opacity: 0.3; transform: skewX(0deg); } 25% { opacity: 0.6; transform: skewX(2deg); } 75% { opacity: 0.4; transform: skewX(-2deg); } }\n" +
        "        #digitalRain { position: fixed; top: 0; left: 0; width: 100%; height: 100%; pointer-events: none; z-index: 3; opacity: 0.12; }\n" +
        "        .main-container { position: relative; z-index: 10; max-width: 1400px; margin: 0 auto; padding: 20px; backdrop-filter: blur(3px); }\n" +
        "        .danger-header { text-align: center; margin-bottom: 30px; border-bottom: 3px solid #ff0033; padding-bottom: 20px; }\n" +
        "        .danger-header h1 { font-size: 2.5em; letter-spacing: 8px; text-shadow: 0 0 10px #ff0033; animation: textPulse 1s infinite; }\n" +
        "        @keyframes textPulse { 0%, 100% { text-shadow: 0 0 10px #ff0033; } 50% { text-shadow: 0 0 20px #ff0033; } }\n" +
        "        .danger-badge { display: inline-block; background: rgba(255,0,51,0.2); border: 1px solid #ff0033; padding: 5px 15px; margin-top: 10px; animation: blink 1s infinite; }\n" +
        "        @keyframes blink { 0%, 100% { opacity: 1; } 50% { opacity: 0.5; } }\n" +
        "        .cyber-card { background: rgba(0, 0, 0, 0.85); border: 1px solid #ff0033; padding: 20px; margin-bottom: 20px; backdrop-filter: blur(10px); box-shadow: 0 0 30px rgba(255,0,51,0.3); transition: all 0.3s; position: relative; overflow: hidden; }\n" +
        "        .cyber-card:hover { box-shadow: 0 0 50px rgba(255,0,51,0.6); transform: translateY(-3px); }\n" +
        "        .cyber-card h3 { color: #ff0033; margin-bottom: 15px; font-size: 1.3em; border-left: 4px solid #ff0033; padding-left: 15px; }\n" +
        "        .danger-input { flex: 1; padding: 12px; background: #000; border: 2px solid #ff0033; color: #ff0033; font-size: 14px; font-family: monospace; outline: none; }\n" +
        "        .danger-input:focus { box-shadow: 0 0 15px #ff0033; }\n" +
        "        .danger-btn { background: linear-gradient(45deg, #ff0033, #990022); color: #000; padding: 10px 20px; border: none; font-weight: bold; font-family: monospace; font-size: 13px; letter-spacing: 2px; cursor: pointer; transition: all 0.3s; }\n" +
        "        .danger-btn:hover { transform: scale(1.03); box-shadow: 0 0 20px #ff0033; }\n" +
        "        .small-btn { padding: 5px 10px; font-size: 10px; background: #222; color: #ff0033; border: 1px solid #ff0033; }\n" +
        "        .cinematic-grid { display: grid; grid-template-columns: repeat(auto-fit, minmax(450px, 1fr)); gap: 20px; margin-bottom: 20px; }\n" +
        "        .url-section { display: flex; gap: 10px; margin-bottom: 15px; flex-wrap: wrap; }\n" +
        "        .button-group { display: flex; gap: 10px; margin-top: 10px; flex-wrap: wrap; }\n" +
        "        .gauge-wrapper { text-align: center; }\n" +
        "        canvas#riskGauge { width: 180px; height: 180px; }\n" +
        "        .risk-label { font-size: 16px; font-weight: bold; margin-top: 8px; text-align: center; }\n" +
        "        .danger-timeline { max-height: 250px; overflow-y: auto; }\n" +
        "        .timeline-item { padding: 6px; margin: 4px 0; background: rgba(255,0,51,0.1); border-left: 3px solid #ff0033; font-size: 10px; animation: slideIn 0.3s ease-out; word-break: break-all; }\n" +
        "        @keyframes slideIn { from { opacity: 0; transform: translateX(-15px); } to { opacity: 1; transform: translateX(0); } }\n" +
        "        .history-item { padding: 5px; margin: 3px 0; background: rgba(0,0,0,0.5); border-left: 3px solid; font-size: 9px; cursor: pointer; word-break: break-all; }\n" +
        "        .history-item:hover { background: rgba(255,0,51,0.2); }\n" +
        "        .qr-section { text-align: center; }\n" +
        "        .qr-method { margin: 15px 0; padding: 15px; background: rgba(255,0,51,0.05); border: 1px solid #ff0033; border-radius: 5px; }\n" +
        "        .qr-method h4 { color: #ff0033; margin-bottom: 10px; font-size: 14px; }\n" +
        "        .qr-upload-input { background: #000; border: 1px solid #ff0033; color: #ff0033; padding: 8px; font-size: 11px; width: 100%; max-width: 250px; }\n" +
        "        #qr-preview { max-width: 150px; margin: 10px auto; display: none; border: 1px solid #ff0033; }\n" +
        "        .qr-status { margin-top: 10px; padding: 8px; background: #000; border: 1px solid #ff0033; border-radius: 5px; font-size: 11px; word-break: break-all; }\n" +
        "        .camera-buttons { display: flex; gap: 10px; justify-content: center; margin-top: 10px; flex-wrap: wrap; }\n" +
        "        #qr-reader { width: 100%; max-width: 350px; margin: 0 auto; }\n" +
        "        #qr-reader video { width: 100%; border: 2px solid #ff0033; border-radius: 10px; }\n" +
        "        .qr-type-badge { display: inline-block; padding: 2px 8px; background: #ff0033; color: #000; border-radius: 3px; font-size: 9px; margin-left: 5px; }\n" +
        "        @media (max-width: 1024px) { .cinematic-grid { grid-template-columns: 1fr; } .danger-header h1 { font-size: 1.5em; } }\n" +
        "        ::-webkit-scrollbar { width: 5px; background: #000; }\n" +
        "        ::-webkit-scrollbar-thumb { background: #ff0033; }\n" +
        "    </style>\n" +
        "</head>\n" +
        "<body>\n" +
        "    <div class=\"danger-bg\"></div>\n" +
        "    <div class=\"scanlines\"></div>\n" +
        "    <div class=\"vhs-glitch\"></div>\n" +
        "    <canvas id=\"digitalRain\"></canvas>\n" +
        "    \n" +
        "    <div class=\"main-container\">\n" +
        "        <div class=\"danger-header\">\n" +
        "            <h1>⚠️ PHISH DETECT ⚠️</h1>\n" +
        "            <div class=\"danger-badge\">[ UNIVERSAL QR ANALYZER ]</div>\n" +
        "            <div style=\"margin-top: 8px; font-size: 10px;\">🔍 Supports: URL | Text | WiFi | vCard | Email | Bitcoin | Any QR</div>\n" +
        "        </div>\n" +
        "        \n" +
        "        <div class=\"cyber-card\">\n" +
        "            <h3>🎯 URL ANALYSIS</h3>\n" +
        "            <div class=\"url-section\">\n" +
        "                <input type=\"text\" id=\"urlInput\" class=\"danger-input\" placeholder=\"Enter URL or paste QR content...\" value=\"http://paypa1.com/secure-login\">\n" +
        "                <button class=\"danger-btn\" onclick=\"analyzeURL()\">🔴 EXECUTE</button>\n" +
        "            </div>\n" +
        "            <div class=\"button-group\">\n" +
        "                <button class=\"danger-btn small-btn\" onclick=\"exportReport()\">📄 PDF REPORT</button>\n" +
        "                <button class=\"danger-btn small-btn\" onclick=\"clearHistory()\">🗑️ CLEAR HISTORY</button>\n" +
        "                <button class=\"danger-btn small-btn\" onclick=\"clearResults()\">🔄 RESET</button>\n" +
        "            </div>\n" +
        "        </div>\n" +
        "        \n" +
        "        <div id=\"resultsSection\" style=\"display:none;\">\n" +
        "            <div class=\"cinematic-grid\">\n" +
        "                <div class=\"cyber-card\">\n" +
        "                    <h3>💀 RISK METER</h3>\n" +
        "                    <div class=\"gauge-wrapper\">\n" +
        "                        <canvas id=\"riskGauge\" width=\"180\" height=\"180\"></canvas>\n" +
        "                        <div id=\"riskLabel\" class=\"risk-label\"></div>\n" +
        "                    </div>\n" +
        "                </div>\n" +
        "                <div class=\"cyber-card\">\n" +
        "                    <h3>🕸️ THREAT RADAR</h3>\n" +
        "                    <canvas id=\"radarChart\"></canvas>\n" +
        "                </div>\n" +
        "            </div>\n" +
        "            \n" +
        "            <div class=\"cinematic-grid\">\n" +
        "                <div class=\"cyber-card\">\n" +
        "                    <h3>📜 ATTACK TIMELINE</h3>\n" +
        "                    <div id=\"timeline\" class=\"danger-timeline\"></div>\n" +
        "                </div>\n" +
        "                <div class=\"cyber-card\">\n" +
        "                    <h3>📷 UNIVERSAL QR ANALYZER</h3>\n" +
        "                    <div class=\"qr-section\">\n" +
        "                        <!-- Method 1: Upload Image -->\n" +
        "                        <div class=\"qr-method\">\n" +
        "                            <h4>📁 METHOD 1: UPLOAD QR IMAGE</h4>\n" +
        "                            <input type=\"file\" id=\"qrFile\" class=\"qr-upload-input\" accept=\"image/*\" onchange=\"readQRFromFile(event)\">\n" +
        "                            <canvas id=\"qr-preview\" style=\"display:none;\"></canvas>\n" +
        "                        </div>\n" +
        "                        \n" +
        "                        <!-- Method 2: Webcam -->\n" +
        "                        <div class=\"qr-method\">\n" +
        "                            <h4>📷 METHOD 2: USE WEBCAM</h4>\n" +
        "                            <div id=\"qr-reader\"></div>\n" +
        "                            <div class=\"camera-buttons\">\n" +
        "                                <button class=\"danger-btn small-btn\" onclick=\"startBackCamera()\">🎥 BACK CAMERA</button>\n" +
        "                                <button class=\"danger-btn small-btn\" onclick=\"startFrontCamera()\">🤳 FRONT CAMERA</button>\n" +
        "                                <button class=\"danger-btn small-btn\" onclick=\"stopQRScanner()\">⏹️ STOP</button>\n" +
        "                            </div>\n" +
        "                        </div>\n" +
        "                        \n" +
        "                        <!-- QR Result -->\n" +
        "                        <div id=\"qr-status\" class=\"qr-status\">💡 Upload a QR code image OR use webcam to scan any QR</div>\n" +
        "                        <div id=\"qr-result\" style=\"margin-top:10px; font-size:11px;\"></div>\n" +
        "                    </div>\n" +
        "                </div>\n" +
        "            </div>\n" +
        "            \n" +
        "            <div class=\"cinematic-grid\">\n" +
        "                <div class=\"cyber-card\">\n" +
        "                    <h3>📜 SCAN HISTORY</h3>\n" +
        "                    <div id=\"historyPanel\" class=\"danger-timeline\" style=\"max-height:180px;\"></div>\n" +
        "                </div>\n" +
        "                <div class=\"cyber-card\">\n" +
        "                    <h3>🔬 FORENSIC REPORT</h3>\n" +
        "                    <div id=\"detailedOutput\" class=\"danger-timeline\" style=\"max-height:180px;\"></div>\n" +
        "                </div>\n" +
        "            </div>\n" +
        "        </div>\n" +
        "    </div>\n" +
        "    \n" +
        "    <script>\n" +
        "        let radarChart = null;\n" +
        "        let qrScanner = null;\n" +
        "        \n" +
        "        // DIGITAL RAIN\n" +
        "        const rainCanvas = document.getElementById('digitalRain');\n" +
        "        const rainCtx = rainCanvas.getContext('2d');\n" +
        "        let rainColumns, rainDrops;\n" +
        "        const rainChars = \"01⚠️💀🔴\";\n" +
        "        \n" +
        "        function initRain() {\n" +
        "            rainCanvas.width = window.innerWidth;\n" +
        "            rainCanvas.height = window.innerHeight;\n" +
        "            rainColumns = Math.floor(rainCanvas.width / 20);\n" +
        "            rainDrops = [];\n" +
        "            for(let i = 0; i < rainColumns; i++) rainDrops[i] = Math.random() * -100;\n" +
        "        }\n" +
        "        \n" +
        "        function drawRain() {\n" +
        "            rainCtx.fillStyle = 'rgba(0, 0, 0, 0.04)';\n" +
        "            rainCtx.fillRect(0, 0, rainCanvas.width, rainCanvas.height);\n" +
        "            rainCtx.fillStyle = '#ff0033';\n" +
        "            rainCtx.font = '11px monospace';\n" +
        "            for(let i = 0; i < rainDrops.length; i++) {\n" +
        "                rainCtx.fillText(rainChars[Math.floor(Math.random() * rainChars.length)], i * 20, rainDrops[i] * 20);\n" +
        "                if(rainDrops[i] * 20 > rainCanvas.height && Math.random() > 0.975) rainDrops[i] = 0;\n" +
        "                rainDrops[i]++;\n" +
        "            }\n" +
        "            requestAnimationFrame(drawRain);\n" +
        "        }\n" +
        "        \n" +
        "        window.addEventListener('resize', () => { initRain(); });\n" +
        "        initRain();\n" +
        "        drawRain();\n" +
        "        \n" +
        "        // DRAW GAUGE\n" +
        "        function drawGauge(score) {\n" +
        "            const canvas = document.getElementById('riskGauge');\n" +
        "            if (!canvas) return;\n" +
        "            const ctx = canvas.getContext('2d');\n" +
        "            const centerX = 90, centerY = 90, radius = 70;\n" +
        "            const angle = (score / 10) * Math.PI;\n" +
        "            canvas.width = 180; canvas.height = 180;\n" +
        "            ctx.clearRect(0, 0, 180, 180);\n" +
        "            ctx.beginPath();\n" +
        "            ctx.arc(centerX, centerY, radius, -Math.PI/2, Math.PI * 1.5);\n" +
        "            ctx.strokeStyle = '#330000';\n" +
        "            ctx.lineWidth = 12;\n" +
        "            ctx.stroke();\n" +
        "            ctx.beginPath();\n" +
        "            ctx.arc(centerX, centerY, radius, -Math.PI/2, -Math.PI/2 + angle);\n" +
        "            let color = score > 7 ? '#ff0033' : (score > 3 ? '#ff6600' : '#00ff33');\n" +
        "            ctx.strokeStyle = color;\n" +
        "            ctx.lineWidth = 12;\n" +
        "            ctx.stroke();\n" +
        "            const needleAngle = -Math.PI/2 + angle;\n" +
        "            const needleX = centerX + Math.cos(needleAngle) * (radius - 18);\n" +
        "            const needleY = centerY + Math.sin(needleAngle) * (radius - 18);\n" +
        "            ctx.beginPath();\n" +
        "            ctx.moveTo(centerX, centerY);\n" +
        "            ctx.lineTo(needleX, needleY);\n" +
        "            ctx.strokeStyle = '#fff';\n" +
        "            ctx.lineWidth = 2;\n" +
        "            ctx.stroke();\n" +
        "            ctx.beginPath();\n" +
        "            ctx.arc(centerX, centerY, 6, 0, 2 * Math.PI);\n" +
        "            ctx.fillStyle = color;\n" +
        "            ctx.fill();\n" +
        "            ctx.fillStyle = '#fff';\n" +
        "            ctx.font = 'bold 16px monospace';\n" +
        "            ctx.fillText(score, centerX - 8, centerY + 28);\n" +
        "        }\n" +
        "        \n" +
        "        // UPDATE RADAR\n" +
        "        function updateRadar(riskScore) {\n" +
        "            const ctx = document.getElementById('radarChart').getContext('2d');\n" +
        "            if (radarChart) radarChart.destroy();\n" +
        "            radarChart = new Chart(ctx, {\n" +
        "                type: 'radar',\n" +
        "                data: { labels: ['PROTOCOL', 'KEYWORDS', 'BRANDS', 'TYPOS', 'STRUCTURE', 'REDIRECT'],\n" +
        "                datasets: [{ label: 'THREAT', data: [Math.min(10, riskScore * 1.3), Math.min(10, riskScore * 0.9), Math.min(10, riskScore * 1.1), Math.min(10, riskScore * 1.6), Math.min(10, riskScore * 0.8), Math.min(10, riskScore * 1.0)], backgroundColor: 'rgba(255,0,51,0.2)', borderColor: '#ff0033', borderWidth: 2 }] },\n" +
        "                options: { responsive: true, scales: { r: { min: 0, max: 10, ticks: { color: '#ff0033', font: { size: 8 } }, grid: { color: '#330000' } } }, plugins: { legend: { labels: { color: '#ff0033', font: { size: 9 } } } } }\n" +
        "            });\n" +
        "        }\n" +
        "        \n" +
        "        // DETECT QR TYPE\n" +
        "        function detectQRType(content) {\n" +
        "            if (content.startsWith('http://') || content.startsWith('https://')) return '🔗 URL';\n" +
        "            if (content.startsWith('WIFI:')) return '📶 WiFi';\n" +
        "            if (content.startsWith('BEGIN:VCARD')) return '📇 vCard';\n" +
        "            if (content.startsWith('mailto:')) return '📧 Email';\n" +
        "            if (content.startsWith('tel:')) return '📞 Phone';\n" +
        "            if (content.startsWith('bitcoin:')) return '₿ Bitcoin';\n" +
        "            if (content.match(/^[0-9]{10,}$/)) return '💳 UPI/Payment';\n" +
        "            if (content.includes('@') && content.includes('.')) return '📧 Email Address';\n" +
        "            return '📝 Text';\n" +
        "        }\n" +
        "        \n" +
        "        // UNIVERSAL QR READER FROM FILE\n" +
        "        function readQRFromFile(event) {\n" +
        "            const file = event.target.files[0];\n" +
        "            if (!file) return;\n" +
        "            \n" +
        "            document.getElementById('qr-status').innerHTML = '🔴 Processing image...';\n" +
        "            document.getElementById('qr-status').style.color = '#ffaa44';\n" +
        "            \n" +
        "            const reader = new FileReader();\n" +
        "            reader.onload = function(e) {\n" +
        "                const img = new Image();\n" +
        "                img.onload = function() {\n" +
        "                    const canvas = document.getElementById('qr-preview');\n" +
        "                    canvas.width = img.width;\n" +
        "                    canvas.height = img.height;\n" +
        "                    const ctx = canvas.getContext('2d');\n" +
        "                    ctx.drawImage(img, 0, 0, img.width, img.height);\n" +
        "                    canvas.style.display = 'block';\n" +
        "                    \n" +
        "                    const imageData = ctx.getImageData(0, 0, canvas.width, canvas.height);\n" +
        "                    const code = jsQR(imageData.data, canvas.width, canvas.height);\n" +
        "                    \n" +
        "                    if (code) {\n" +
        "                        const qrType = detectQRType(code.data);\n" +
        "                        document.getElementById('qr-status').innerHTML = `✅ QR DETECTED! Type: ${qrType}<br>📱 Content: ${code.data.substring(0, 100)}${code.data.length > 100 ? '...' : ''}`;\n" +
        "                        document.getElementById('qr-status').style.color = '#00ff00';\n" +
        "                        \n" +
        "                        // If it's a URL, analyze it\n" +
        "                        if (code.data.startsWith('http://') || code.data.startsWith('https://')) {\n" +
        "                            document.getElementById('urlInput').value = code.data;\n" +
        "                            analyzeURL();\n" +
        "                        } else {\n" +
        "                            document.getElementById('qr-result').innerHTML = `<span style=\"color:#ffaa44;\">⚠️ This QR contains ${qrType} data, not a URL. Cannot analyze for phishing.</span>`;\n" +
        "                            document.getElementById('urlInput').value = code.data;\n" +
        "                        }\n" +
        "                    } else {\n" +
        "                        document.getElementById('qr-status').innerHTML = '❌ No QR code found. Try a clearer image with better lighting.';\n" +
        "                        document.getElementById('qr-status').style.color = '#ff0033';\n" +
        "                    }\n" +
        "                };\n" +
        "                img.src = e.target.result;\n" +
        "            };\n" +
        "            reader.readAsDataURL(file);\n" +
        "        }\n" +
        "        \n" +
        "        // WEBCAM QR SCANNER\n" +
        "        async function startScanner(cameraType) {\n" +
        "            const qrContainer = document.getElementById('qr-reader');\n" +
        "            if (!qrContainer) return;\n" +
        "            \n" +
        "            if (qrScanner) { await stopQRScanner(); }\n" +
        "            qrContainer.innerHTML = '';\n" +
        "            \n" +
        "            const cameraId = cameraType === 'front' ? 'user' : 'environment';\n" +
        "            document.getElementById('qr-status').innerHTML = `🔴 Starting ${cameraType === 'front' ? 'FRONT' : 'BACK'} camera...`;\n" +
        "            \n" +
        "            try {\n" +
        "                qrScanner = new Html5Qrcode(\"qr-reader\");\n" +
        "                const config = { fps: 20, qrbox: { width: 250, height: 250 } };\n" +
        "                \n" +
        "                await qrScanner.start(\n" +
        "                    { facingMode: cameraId },\n" +
        "                    config,\n" +
        "                    (decodedText) => {\n" +
        "                        const qrType = detectQRType(decodedText);\n" +
        "                        document.getElementById('qr-status').innerHTML = `✅ QR DETECTED! Type: ${qrType}<br>📱 Content: ${decodedText.substring(0, 80)}`;\n" +
        "                        document.getElementById('qr-status').style.color = '#00ff00';\n" +
        "                        document.getElementById('urlInput').value = decodedText;\n" +
        "                        \n" +
        "                        if (decodedText.startsWith('http://') || decodedText.startsWith('https://')) {\n" +
        "                            analyzeURL();\n" +
        "                        } else {\n" +
        "                            document.getElementById('qr-result').innerHTML = `<span style=\"color:#ffaa44;\">⚠️ QR contains ${qrType} data (not a URL)</span>`;\n" +
        "                        }\n" +
        "                        setTimeout(() => stopQRScanner(), 2000);\n" +
        "                    },\n" +
        "                    (errorMsg) => {\n" +
        "                        if (errorMsg && errorMsg.includes(\"No QR\")) {\n" +
        "                            document.getElementById('qr-status').innerHTML = `📷 Scanning with ${cameraType === 'front' ? 'FRONT' : 'BACK'} camera... Point at QR`;\n" +
        "                        }\n" +
        "                    }\n" +
        "                );\n" +
        "                document.getElementById('qr-status').innerHTML = `✅ ${cameraType === 'front' ? 'FRONT' : 'BACK'} camera active - Show QR code`;\n" +
        "                document.getElementById('qr-status').style.color = '#00ff00';\n" +
        "            } catch (err) {\n" +
        "                document.getElementById('qr-status').innerHTML = `❌ Camera error: ${err.message}`;\n" +
        "                document.getElementById('qr-status').style.color = '#ff0033';\n" +
        "            }\n" +
        "        }\n" +
        "        \n" +
        "        function startBackCamera() { startScanner('back'); }\n" +
        "        function startFrontCamera() { startScanner('front'); }\n" +
        "        \n" +
        "        async function stopQRScanner() {\n" +
        "            if (qrScanner) {\n" +
        "                try {\n" +
        "                    await qrScanner.stop();\n" +
        "                    await qrScanner.clear();\n" +
        "                } catch(e) {}\n" +
        "                qrScanner = null;\n" +
        "                document.getElementById('qr-status').innerHTML = '⏹️ Scanner stopped. Upload image or restart camera.';\n" +
        "                document.getElementById('qr-status').style.color = '#ffaa44';\n" +
        "            }\n" +
        "        }\n" +
        "        \n" +
        "        // HISTORY FUNCTIONS\n" +
        "        function saveToHistory(url, score, verdict) {\n" +
        "            let history = JSON.parse(localStorage.getItem('phishHistory') || '[]');\n" +
        "            history.unshift({ url: url.substring(0, 45), score: score, date: new Date().toLocaleString() });\n" +
        "            history = history.slice(0, 10);\n" +
        "            localStorage.setItem('phishHistory', JSON.stringify(history));\n" +
        "            displayHistory();\n" +
        "        }\n" +
        "        \n" +
        "        function displayHistory() {\n" +
        "            const history = JSON.parse(localStorage.getItem('phishHistory') || '[]');\n" +
        "            let html = '';\n" +
        "            if (history.length === 0) { html = '<div class=\"timeline-item\">No scans yet</div>'; }\n" +
        "            else { history.forEach(item => { let color = item.score > 5 ? '#ff0033' : (item.score > 2 ? '#ffaa44' : '#00ff66'); html += `<div class=\"history-item\" style=\"border-left-color: ${color};\" onclick=\"document.getElementById('urlInput').value='${item.url.replace(/'/g, \"\\\\'\")}'; analyzeURL();\">💀 ${item.date.substring(0, 12)} | Score: ${item.score}</div>`; }); }\n" +
        "            document.getElementById('historyPanel').innerHTML = html;\n" +
        "        }\n" +
        "        \n" +
        "        function clearHistory() { localStorage.removeItem('phishHistory'); displayHistory(); }\n" +
        "        function clearResults() { document.getElementById('resultsSection').style.display = 'none'; }\n" +
        "        \n" +
        "        function populateTimeline(findings) {\n" +
        "            const timelineDiv = document.getElementById('timeline');\n" +
        "            if (!findings || findings.trim() === '') { timelineDiv.innerHTML = '<div class=\"timeline-item\">✅ NO THREATS DETECTED</div>'; return; }\n" +
        "            const lines = findings.split('\\n'); let html = '';\n" +
        "            lines.forEach(line => { if (line.trim()) { html += `<div class=\"timeline-item\">💀 ${new Date().toLocaleTimeString()} - ${line.substring(0, 80)}</div>`; } });\n" +
        "            timelineDiv.innerHTML = html;\n" +
        "        }\n" +
        "        \n" +
        "        function exportReport() { const element = document.getElementById('resultsSection'); html2pdf().from(element).set({ margin: 0.5, filename: 'THREAT_REPORT.pdf' }).save(); }\n" +
        "        function escapeHtml(text) { return text.replace(/[&<>]/g, function(m) { if (m === '&') return '&amp;'; if (m === '<') return '&lt;'; if (m === '>') return '&gt;'; return m; }); }\n" +
        "        \n" +
        "        // MAIN ANALYSIS\n" +
        "        async function analyzeURL() {\n" +
        "            const url = document.getElementById('urlInput').value.trim();\n" +
        "            if (!url) { alert('ENTER URL TO ANALYZE'); return; }\n" +
        "            document.getElementById('resultsSection').style.display = 'block';\n" +
        "            document.getElementById('detailedOutput').innerHTML = '<div class=\"timeline-item\">🔴 INITIALIZING NEURAL SCAN...</div>';\n" +
        "            try {\n" +
        "                const response = await fetch('/analyze', { method: 'POST', body: url });\n" +
        "                const data = await response.json();\n" +
        "                drawGauge(data.score);\n" +
        "                updateRadar(data.score);\n" +
        "                populateTimeline(data.findings);\n" +
        "                let riskLabel = data.score > 7 ? '💀 HIGH RISK - TERMINATE 💀' : (data.score > 3 ? '⚠️ SUSPICIOUS - INVESTIGATE ⚠️' : '✅ SAFE - MONITOR ✅');\n" +
        "                document.getElementById('riskLabel').innerHTML = riskLabel;\n" +
        "                document.getElementById('detailedOutput').innerHTML = '<pre style=\"color:#ff0033; font-size:10px; white-space:pre-wrap;\">' + escapeHtml(data.output) + '</pre>';\n" +
        "                saveToHistory(url, data.score, data.verdict);\n" +
        "            } catch (error) { document.getElementById('detailedOutput').innerHTML = '<div class=\"timeline-item\">❌ ERROR: ' + error.message + '</div>'; }\n" +
        "        }\n" +
        "        \n" +
        "        setTimeout(() => { analyzeURL(); displayHistory(); }, 500);\n" +
        "    </script>\n" +
        "</body>\n" +
        "</html>";
    }
}