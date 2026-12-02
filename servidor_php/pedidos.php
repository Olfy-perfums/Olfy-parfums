<?php
require __DIR__ . '/lib.php';
// GET ?email=x -> lista de pedidos pagos/pendentes do cliente
try {
    $st = db()->prepare("SELECT id,status,total_centavos,codigo_rastreio,criado_em,itens_json FROM pedidos WHERE email=? ORDER BY id DESC LIMIT 50");
    $st->execute([trim($_GET['email'] ?? '')]);
    $out = [];
    foreach ($st->fetchAll() as $p) {
        $out[] = ['id' => (int)$p['id'], 'status' => $p['status'], 'total' => $p['total_centavos'] / 100,
                  'codigo_rastreio' => $p['codigo_rastreio'], 'criado_em' => $p['criado_em'],
                  'itens' => json_decode($p['itens_json'] ?: '[]', true)];
    }
    json_out($out);
} catch (Throwable $e) { json_out(['erro' => $e->getMessage()], 500); }
