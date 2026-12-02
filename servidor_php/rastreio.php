<?php
require __DIR__ . '/lib.php';
// GET ?id=N -> {pedido_id, status, codigo, transportadora, eventos:[{data,status,local}]}
try {
    $st = db()->prepare("SELECT * FROM pedidos WHERE id=?"); $st->execute([(int)($_GET['id'] ?? 0)]);
    $p = $st->fetch();
    if (!$p) json_out(['erro' => 'Pedido não encontrado'], 404);
    json_out(['pedido_id' => (int)$p['id'], 'status' => $p['status'], 'codigo' => $p['codigo_rastreio'],
              'transportadora' => $p['transportadora'], 'eventos' => rastrear($p)]);
} catch (Throwable $e) { json_out(['erro' => $e->getMessage()], 500); }
