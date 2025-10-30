<?php
include 'conexion.php';

if ($_SERVER["REQUEST_METHOD"] != "POST") {
    die("Error: Método de solicitud no válido.");
}

// Validar y limpiar las entradas del usuario
$id_cliente = filter_input(INPUT_POST, 'id_cliente', FILTER_VALIDATE_INT);
$id_producto = filter_input(INPUT_POST, 'id_producto', FILTER_VALIDATE_INT);
$cantidad = filter_input(INPUT_POST, 'cantidad', FILTER_VALIDATE_INT);

// verificar si las entradas son válidas
if (!$id_cliente || !$id_producto || !$cantidad || $cantidad <= 0) {
    die("Error: Datos de entrada inválidos.");
}

// se ejecutan todas las operaciones correctamente o ninguna
$conn->begin_transaction();
$venta_exitosa = false;

try {
    // se obtiene el precio y stock actual del producto
    $query = "SELECT precio, stock FROM productos WHERE id_producto = ?";
    $stmt = $conn->prepare($query);
    $stmt->bind_param("i", $id_producto);
    $stmt->execute();
    $result = $stmt->get_result();
    
    if ($result->num_rows === 0) {
        throw new Exception("Error: Producto no encontrado.");
    }
    
    $res = $result->fetch_assoc();
    $precio_unitario = $res['precio'];
    $stock_actual = $res['stock'];
    
    // Verificar el stock disponible
    if ($stock_actual < $cantidad) {
        throw new Exception("Stock insuficiente. Stock actual: " . $stock_actual);
    }
    
    // Calcular el total de la venta en el servidor
    $total_calculado = $precio_unitario * $cantidad;
    
    // Registrar Venta 
    $query_insert = "INSERT INTO ventas (id_cliente, id_producto, cantidad, total_venta) 
                     VALUES (?, ?, ?, ?)";
    $stmt_insert = $conn->prepare($query_insert);
    $stmt_insert->bind_param("iiid", $id_cliente, $id_producto, $cantidad, $total_calculado); // i=entero, d=double/decimal
    
    if (!$stmt_insert->execute()) {
        throw new Exception("Error al insertar la venta: " . $conn->error);
    }

    // Actualizar Stock
    $query_update = "UPDATE productos SET stock = stock - ? WHERE id_producto = ?";
    $stmt_update = $conn->prepare($query_update);
    $stmt_update->bind_param("ii", $cantidad, $id_producto);
    
    if (!$stmt_update->execute()) {
        throw new Exception("Error al actualizar el stock: " . $conn->error);
    }

    // Confirmar la Transacción
    $conn->commit();
    echo "Venta registrada con éxito. Total: " . number_format($total_calculado, 2) . " USD";
    
} catch (Exception $e) {
    // Revertir la Transacción si hay algún error
    $conn->rollback();
    echo $e->getMessage();
}

// Cerrar la conexión
$conn->close();
?>