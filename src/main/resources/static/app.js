const state = {
    map: null,
    polyline: null,
    marker: null,
    passedPath: [],
    stompClient: null,
    mapLoaded: false,
    currentMode: "idle"
};

const infoFields = [
    ["deviceId", "设备号"],
    ["timestamp", "时间戳"],
    ["heading", "航向(°)"],
    ["roll", "横滚(°)"],
    ["pitch", "俯仰(°)"],
    ["gyroX", "角速度X(°/s)"],
    ["gyroY", "角速度Y(°/s)"],
    ["gyroZ", "角速度Z(°/s)"],
    ["accelX", "加速度X(m/s2)"],
    ["accelY", "加速度Y(m/s2)"],
    ["accelZ", "加速度Z(m/s2)"],
    ["latitude", "纬度"],
    ["longitude", "经度"],
    ["altitude", "高度(m)"],
    ["radarAltitude", "雷达高度(m)"],
    ["groundSpeed", "地速(m/s)"],
    ["verticalSpeed", "天向速度(m/s)"]
];

document.addEventListener("DOMContentLoaded", () => {
    bindEvents();
    restoreAmapKey();
    refreshPorts();
    refreshReplayDates();
    connectWebSocket();
    renderInfo(null);
    fetchReplayStatus();
});

function bindEvents() {
    document.getElementById("loadMapBtn").addEventListener("click", loadMap);
    document.getElementById("refreshPortsBtn").addEventListener("click", refreshPorts);
    document.getElementById("openPortBtn").addEventListener("click", openPort);
    document.getElementById("closePortBtn").addEventListener("click", closePort);
    document.getElementById("refreshDatesBtn").addEventListener("click", refreshReplayDates);
    document.getElementById("startReplayBtn").addEventListener("click", startReplay);
    document.getElementById("pauseReplayBtn").addEventListener("click", pauseReplay);
    document.getElementById("resumeReplayBtn").addEventListener("click", resumeReplay);
    document.getElementById("stopReplayBtn").addEventListener("click", stopReplay);
}

function restoreAmapKey() {
    const key = localStorage.getItem("flightReplay.amapKey") || "";
    document.getElementById("amapKey").value = key;
}

async function loadMap() {
    const key = document.getElementById("amapKey").value.trim();
    if (!key) {
        setStatus("请先输入高德 Key");
        return;
    }

    localStorage.setItem("flightReplay.amapKey", key);

    try {
        if (!state.mapLoaded) {
            await AMapLoader.load({
                key,
                version: "2.0"
            });
            state.map = new AMap.Map("map", {
                viewMode: "3D",
                zoom: 10,
                center: [116.397428, 39.90923]
            });
            state.polyline = new AMap.Polyline({
                path: [],
                strokeColor: "#1677ff",
                strokeWeight: 4,
                showDir: true
            });
            state.marker = new AMap.Marker({
                position: [116.397428, 39.90923],
                offset: new AMap.Pixel(-13, -13),
                anchor: "center",
                title: "飞行器",
                content: '<div class="aircraft-marker">▲</div>'
            });
            state.map.add([state.polyline, state.marker]);
            state.mapLoaded = true;
            setStatus("地图已加载");
        } else {
            setStatus("地图已加载，无需重复初始化");
        }
    } catch (error) {
        console.error(error);
        setStatus("地图加载失败，请检查 Key 或网络");
    }
}

async function refreshPorts() {
    try {
        const ports = await fetchJson("/api/serial/ports");
        const select = document.getElementById("portSelect");
        select.innerHTML = "";
        ports.forEach(port => {
            const option = document.createElement("option");
            option.value = port;
            option.textContent = port;
            select.appendChild(option);
        });
        if (!ports.length) {
            const option = document.createElement("option");
            option.value = "";
            option.textContent = "未发现串口";
            select.appendChild(option);
        }
        setStatus(`已刷新串口，共 ${ports.length} 个`);
    } catch (error) {
        console.error(error);
        setStatus("刷新串口失败");
    }
}

async function openPort() {
    const payload = {
        portName: document.getElementById("portSelect").value,
        baudRate: Number(document.getElementById("baudRate").value || 115200),
        dataBits: Number(document.getElementById("dataBits").value || 8),
        stopBits: Number(document.getElementById("stopBits").value || 1),
        parity: Number(document.getElementById("parity").value || 0)
    };

    try {
        const result = await fetchJson("/api/serial/open", {
            method: "POST",
            headers: { "Content-Type": "application/json" },
            body: JSON.stringify(payload)
        });
        setStatus(result.success ? "串口已打开，开始接收实时数据" : "串口打开失败");
    } catch (error) {
        console.error(error);
        setStatus("串口打开失败");
    }
}

async function closePort() {
    try {
        await fetchJson("/api/serial/close", { method: "POST" });
        setStatus("串口已关闭");
    } catch (error) {
        console.error(error);
        setStatus("串口关闭失败");
    }
}

async function refreshReplayDates() {
    try {
        const dates = await fetchJson("/api/replay/dates");
        const select = document.getElementById("replayDate");
        select.innerHTML = "";
        dates.forEach(date => {
            const option = document.createElement("option");
            option.value = date;
            option.textContent = date;
            select.appendChild(option);
        });
        if (!dates.length) {
            const option = document.createElement("option");
            option.value = "";
            option.textContent = "暂无回放数据";
            select.appendChild(option);
        }
        setStatus(`已刷新回放日期，共 ${dates.length} 天`);
    } catch (error) {
        console.error(error);
        setStatus("刷新回放日期失败");
    }
}

async function fetchReplayStatus() {
    try {
        updateReplayStatus(await fetchJson("/api/replay/status"));
    } catch (error) {
        console.error(error);
    }
}

async function startReplay() {
    resetPath();
    state.currentMode = "replay";

    const date = document.getElementById("replayDate").value;
    const speed = Number(document.getElementById("replaySpeed").value || 1);
    if (!date) {
        setStatus("请先选择回放日期");
        return;
    }

    try {
        const result = await fetchJson(`/api/replay/start?date=${encodeURIComponent(date)}&speed=${encodeURIComponent(speed)}`, {
            method: "POST"
        });
        setStatus(`开始回放：${date}，帧数 ${result.frames}`);
        await fetchReplayStatus();
    } catch (error) {
        console.error(error);
        setStatus("启动回放失败");
    }
}

async function pauseReplay() {
    try {
        const result = await fetchJson("/api/replay/pause", { method: "POST" });
        updateReplayStatus(result.status);
        setStatus("回放已暂停");
    } catch (error) {
        console.error(error);
        setStatus("暂停回放失败");
    }
}

async function resumeReplay() {
    try {
        const result = await fetchJson("/api/replay/resume", { method: "POST" });
        updateReplayStatus(result.status);
        setStatus("回放已继续");
    } catch (error) {
        console.error(error);
        setStatus("继续回放失败");
    }
}

async function stopReplay() {
    try {
        await fetchJson("/api/replay/stop", { method: "POST" });
        state.currentMode = "idle";
        updateReplayStatus({ status: "idle", progress: 0, currentIndex: 0, totalFrames: 0 });
        setStatus("已停止回放");
    } catch (error) {
        console.error(error);
        setStatus("停止回放失败");
    }
}

function connectWebSocket() {
    const client = new StompJs.Client({
        webSocketFactory: () => new SockJS("/ws/flight"),
        reconnectDelay: 3000,
        debug: () => {}
    });

    client.onConnect = () => {
        setStatus("WebSocket 已连接");
        client.subscribe("/topic/flight/realtime", message => {
            state.currentMode = "realtime";
            handleFrame(JSON.parse(message.body), false);
        });
        client.subscribe("/topic/flight/replay", message => {
            handleFrame(JSON.parse(message.body), true);
        });
        client.subscribe("/topic/flight/replay/status", message => {
            updateReplayStatus(JSON.parse(message.body));
        });
    };

    client.onStompError = frame => {
        console.error(frame);
        setStatus("WebSocket 连接异常");
    };

    client.activate();
    state.stompClient = client;
}

function handleFrame(frame, fromReplay) {
    renderInfo(frame);
    if (!isValidPoint(frame)) {
        return;
    }

    const point = [frame.longitude, frame.latitude];
    state.passedPath.push(point);

    if (state.mapLoaded) {
        state.marker.setPosition(point);
        rotateMarker(frame.heading);
        state.polyline.setPath(state.passedPath);
        if (state.passedPath.length === 1) {
            state.map.setZoomAndCenter(13, point);
        } else if (fromReplay) {
            state.map.setFitView([state.polyline, state.marker], false, [60, 60, 60, 360]);
        } else {
            state.map.setCenter(point);
        }
    }

    const modeLabel = fromReplay ? "回放" : "实时";
    setStatus(`${modeLabel}数据更新：${formatNumber(frame.longitude, 6)}, ${formatNumber(frame.latitude, 6)}`);
}

function rotateMarker(heading) {
    const marker = document.querySelector(".aircraft-marker");
    if (!marker || !Number.isFinite(heading)) {
        return;
    }
    marker.style.transform = `rotate(${heading}deg)`;
}

function resetPath() {
    state.passedPath = [];
    if (state.polyline) {
        state.polyline.setPath([]);
    }
}

function isValidPoint(frame) {
    return frame && Number.isFinite(frame.longitude) && Number.isFinite(frame.latitude);
}

function updateReplayStatus(status) {
    const replayStatus = document.getElementById("replayStatus");
    const progressBar = document.getElementById("progressBar");
    const progressText = document.getElementById("progressText");

    const progress = Number(status?.progress || 0);
    const percent = Math.max(0, Math.min(100, Math.round(progress * 100)));
    progressBar.value = String(percent);
    progressText.textContent = `${percent}%`;

    const text = `状态：${translateReplayStatus(status?.status)} | 日期：${status?.date || "-"} | 进度：${status?.currentIndex || 0}/${status?.totalFrames || 0} | 倍速：${formatReplaySpeed(status?.speed)}`;
    replayStatus.textContent = text;
}

function translateReplayStatus(status) {
    switch (status) {
        case "running":
            return "运行中";
        case "paused":
            return "已暂停";
        case "completed":
            return "已完成";
        default:
            return "空闲";
    }
}

function formatReplaySpeed(speed) {
    if (!Number.isFinite(speed)) {
        return "-";
    }
    return `${Number(speed).toFixed(1)}x`;
}

function renderInfo(frame) {
    const container = document.getElementById("info");
    container.innerHTML = "";
    infoFields.forEach(([field, label]) => {
        const item = document.createElement("div");
        const value = frame ? frame[field] : "-";
        item.textContent = `${label}: ${formatValue(value)}`;
        container.appendChild(item);
    });
}

function formatValue(value) {
    if (value === null || value === undefined || value === "") {
        return "-";
    }
    if (typeof value === "number") {
        return formatNumber(value, 3);
    }
    return value;
}

function formatNumber(value, fractionDigits) {
    return Number(value).toFixed(fractionDigits);
}

function setStatus(text) {
    document.getElementById("status").textContent = text;
}

async function fetchJson(url, options) {
    const response = await fetch(url, options);
    if (!response.ok) {
        throw new Error(`HTTP ${response.status}`);
    }
    return response.json();
}
