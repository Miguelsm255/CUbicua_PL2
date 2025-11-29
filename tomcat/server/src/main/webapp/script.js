// Variable global para controlar la pestaña activa (history o latest)
var currentMode = 'history'; 

// --- NUEVA VARIABLE: Para guardar el temporizador del auto-refresco ---
var refreshInterval = null; 

$(document).ready(function () {
    // Poner la fecha por defecto (Hoy)
    var today = new Date().toISOString().split('T')[0]; 
    // OJO: Si estás probando con datos antiguos, descomenta la siguiente línea:
    // today = "2025-11-01"; 
    
    $('#filterDate').val('');
    
    // Configuración inicial de la interfaz
    updateInterface();
    
    // Cargar datos al iniciar
    searchData();
});

// --- NUEVA FUNCIÓN: Lógica del Interruptor (Switch) ---
function toggleAutoRefresh() {
    var isChecked = $('#autoRefreshToggle').is(':checked');
    var btnManual = $('#btnManualUpdate'); // Asegúrate de que el botón en HTML tenga este ID

    if (isChecked) {
        // PRECAUCIÓN: Antes de activar el bucle, verificamos si los filtros son válidos
        // para evitar un bucle infinito de alertas si falta la calle.
        var street = $('#filterStreet').val().trim();
        var sensor = $('#filterSensor').val().trim();
        
        if (sensor !== "" && street === "") {
            alert("⚠️ No se puede activar el auto-refresco: Falta la Calle ID.");
            $('#autoRefreshToggle').prop('checked', false); // Apagamos el switch automáticamente
            return;
        }

        // ACTIVADO:
        // 1. Deshabilitar botón manual, ponerlo gris y cambiar texto
        btnManual.prop('disabled', true);
        btnManual.css('opacity', '0.6'); // Efecto visual gris
        btnManual.css('cursor', 'not-allowed');
        btnManual.text("🚫 Actualizando auto...");
        
        // 2. Iniciar el intervalo (200ms = 0.2 segundos)
        refreshInterval = setInterval(function() {
            // Llamamos a tu función searchData existente
            searchData(); 
        }, 200);
        
    } else {
        // DESACTIVADO:
        // 1. Parar el intervalo
        clearInterval(refreshInterval);
        
        // 2. Reactivar botón manual y restaurar estilo
        btnManual.prop('disabled', false);
        btnManual.css('opacity', '1');
        btnManual.css('cursor', 'pointer');
        btnManual.text("🔄 Actualizar Tabla");
    }
}

// ---------------------------------------------------------
// --- A PARTIR DE AQUÍ ESTÁ TU CÓDIGO ORIGINAL INTACTO ---
// ---------------------------------------------------------

// Función para cambiar de pestaña (Histórico vs Último Estado)
function switchMode(mode) {
    currentMode = mode;
    updateInterface();
    searchData();
}

// Función para actualizar la UI según el modo
// Función para actualizar la UI según el modo
function updateInterface() {
    // 1. Estilos de los botones de pestañas
    $('.tab-button').removeClass('active');
    
    if(currentMode === 'latest') {
        // MODO TIEMPO REAL
        $('#tabLatest').addClass('active');
        
        // Ocultamos el calendario
        $('#filterDate').hide();
        // Mostramos la etiqueta bonita
        $('#latestLabel').show();
        
    } else {
        // MODO HISTÓRICO
        $('#tabHistory').addClass('active');
        
        // Mostramos el calendario
        $('#filterDate').show();
        // Ocultamos la etiqueta
        $('#latestLabel').hide();
    }
}

function searchData() {
    // 1. Recoger valores de los filtros
    var date = $('#filterDate').val();
    var type = $('#filterType').val();
    var street = $('#filterStreet').val().trim(); // Quitamos espacios extra
    var sensor = $('#filterSensor').val().trim();

    // --- VALIDACIÓN: REGLA DE NEGOCIO ---
    // Si hay Sensor ID, OBLIGATORIAMENTE debe haber Calle ID
    if (sensor !== "" && street === "") {
        // Solo mostramos la alerta si NO estamos en modo automático para no saturar
        if (!$('#autoRefreshToggle').is(':checked')) {
             alert("⚠️ ATENCIÓN:\n\nPara filtrar por un Sensor concreto, es OBLIGATORIO indicar también la 'Calle ID' donde se encuentra.\n\n(Puede haber sensores con el mismo nombre en calles distintas).");
        }
        return; // Detenemos la función
    }
    // ------------------------------------

    // Log solo si no es automático para no ensuciar la consola
    if (!$('#autoRefreshToggle').is(':checked')) {
        console.log("Buscando...", { mode: currentMode, date, type, street, sensor });
    }

    // 2. Petición AJAX al servidor
    $.ajax({
        url: "/serverUbicua/GetData",
        type: 'GET',
        data: { 
            date: date,
            street_id: street,
            sensor_id: sensor,
            sensor_type: type,
            mode: currentMode 
        },
        dataType: 'json',
        success: function (resp) {
            $("#dataTable").empty();
            
            if (!resp || resp.length === 0) {
                // Mensaje discreto si está en auto
                var msg = $('#autoRefreshToggle').is(':checked') ? "Esperando datos..." : "No se encontraron datos con estos filtros";
                $("#dataTable").append("<tr><td colspan='5' style='text-align:center; padding:20px; color: #666;'>" + msg + "</td></tr>");
                return;
            }

            // 3. Generar filas
            var newRow = "";
            $.each(resp, function (i, item) {
                // Formateamos los detalles
                var details = formatDetails(item.sensor_type, item.data);
                
                // Extraer solo la hora para la tabla (HH:MM:SS)
                var time = item.timestamp ? item.timestamp.split(" ")[1] : "N/A";
                if(time.includes('.')) time = time.split('.')[0];

                newRow += "<tr>";
                newRow += "<td>" + time + "</td>";
                newRow += "<td><strong>" + item.sensor_id + "</strong></td>";
                newRow += "<td>" + translateType(item.sensor_type) + "</td>";
                newRow += "<td>" + (item.street_id || "-") + "</td>";
                newRow += "<td style='font-size: 0.95em;'>" + details + "</td>";
                newRow += "</tr>";
            });
            $("#dataTable").append(newRow);
        },
        error: function(xhr, status, error) {
            // Evitamos borrar la tabla en modo auto si falla una petición puntual (parpadeo)
            if (!$('#autoRefreshToggle').is(':checked')) {
                console.error("Error cargando datos:", error);
                $("#dataTable").empty();
                $("#dataTable").append("<tr><td colspan='5' style='color:red; text-align:center'>Error de conexión con el servidor</td></tr>");
            }
        }
    });
}

// Función auxiliar para navegar a la URL directamente
function goToUrl() {
    var date = $('#filterDate').val();
    var type = $('#filterType').val();
    var street = $('#filterStreet').val();
    var sensor = $('#filterSensor').val();
    
    // Validación también aquí para evitar URLs rotas o confusas
    if (sensor !== "" && street === "") {
        alert("Para ver el JSON de un sensor, indica también la Calle ID.");
        return;
    }
    
    var url = "/serverUbicua/GetData?date=" + date + "&mode=" + currentMode;
    if(type) url += "&sensor_type=" + type;
    if(street) url += "&street_id=" + street;
    if(sensor) url += "&sensor_id=" + sensor;
    
    window.open(url, '_blank');
}

// Función para poner iconos bonitos al tipo
function translateType(type) {
    switch(type) {
        case 'traffic_light': return '🚦 Semáforo';
        case 'traffic_counter': return '🚗 Tráfico';
        case 'weather': return '⛅ Clima';
        case 'information_display': return '📺 Pantalla';
        default: return type;
    }
}

// Función para mostrar los datos clave según el sensor
function formatDetails(type, data) {
    if (!data) return "Sin datos";
    
    var html = "";
    
    // --- SEMÁFOROS ---
    if (type === 'traffic_light') {
        var state = (data.current_state || "").toLowerCase();
        var color = 'gray'; 
        
        if (state === 'green') color = '#4CAF50';
        else if (state === 'red') color = '#F44336';
        else if (state === 'amber' || state === 'yellow') color = '#FF9800'; 
        
        html += "<span style='color:" + color + "; font-size:1.2em'>●</span> ";
        html += "<b style='color:" + color + "'>" + state.toUpperCase() + "</b>";
        
        if (data.time_remaining_seconds !== undefined) {
            html += " (" + data.time_remaining_seconds + "s)";
        }
        html += "<br>"; 
        
        if (data.pedestrian_waiting) html += "🚶 Peatón espera | ";
        if (data.pedestrian_button_pressed) html += " <span style='color:blue; font-weight:bold'>[ BOTÓN PULSADO 🔘 ]</span>";
        if (data.bus_coming) html += " <b style='color:purple'>[ BUS 🚌 ]</b>";
        if (data.malfunction_detected) html += " ⚠️ <b style='color:red'>AVERÍA</b> ⚠️";
    } 
    // --- CONTADORES DE TRÁFICO ---
    else if (type === 'traffic_counter') {
        html += "🚗: <b>" + data.vehicle_count + "</b>";
        html += " | 🚶: <b>" + data.pedestrian_count + "</b>";
        html += " | 🚲: <b>" + data.bicycle_count + "</b>";
        html += "<br>";
        html += "Densidad: " + (data.traffic_density || "-");
        html += " | Ocupación: " + data.occupancy_percentage + "%";
        html += " | Vel: " + data.average_speed_kmh + " km/h";
    }
    // --- METEOROLOGÍA ---
    else if (type === 'weather') {
        html += "🌡️ <b>" + data.temperature_celsius + "°C</b>";
        html += " | 💧 " + data.humidity_percent + "%";
        html += " | 🌬️ " + data.wind_speed_kmh + " km/h";
        html += "<br>";
        html += "Aire (AQI): <b>" + data.air_quality_index + "</b>";
        html += " | Presión: " + data.atmospheric_pressure_hpa + " hPa";
        if(data.uv_index !== undefined) html += " | UV: " + data.uv_index;
    }
    // --- PANTALLAS DE INFORMACIÓN ---
    else if (type === 'information_display') {
        var statusColor = data.display_status === 'active' ? 'green' : 'red';
        html += "Estado: <b style='color:" + statusColor + "'>" + data.display_status.toUpperCase() + "</b>";
        html += " | Brillo: " + data.brightness_level + "%";
        html += "<br>";
        html += "💬 <i>\"" + (data.current_message || "Sin mensaje") + "\"</i>";
        html += " | ⚡ " + data.energy_consumption_watts + "W";
    }
    else {
        html = JSON.stringify(data).substring(0, 60) + "...";
    }
    
    return html;
}