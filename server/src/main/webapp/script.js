$(document).ready(function () {
    loadData();
});

function loadData() {
    $.ajax({
        data: {},
        url: "/serverUbicua/GetData",
        type: 'post',
        async: false,
        success: function (response) {
            // Es buena práctica verificar si la respuesta ya es un objeto o un string
            var resp = (typeof response === "string") ? JSON.parse(response) : response;
            
            console.log(resp);
            $("#dataTable").empty();
            var newRow = "";
            $.each(resp, function (i, value) {
                newRow += "<tr>";
                newRow += "<td>" + value.date + "</td>";
                newRow += "<td>" + value.value + " &deg;C</td>";
                newRow += "</tr>";
            });
            $("#dataTable").append(newRow);
        }
    });
}

function insertData() {
    var value = $('#newValue').val();
    $.ajax({
        data: { value: value },
        url: "/ubicuaServer/SetData",
        type: 'post',
        async: false,
        success: function (response) {
            loadData();
            // Opcional: Limpiar el input después de enviar
            $('#newValue').val('');
        }
    });
}
