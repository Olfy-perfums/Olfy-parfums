<?php
require __DIR__ . '/lib.php';
// GET ?id=N -> {id,status,total,codigo_rastreio,...}. Se ainda pendente, confirma direto no Stripe (funciona sem webhook).
try {
    $id = (int)($_GET['id'] ?? 0);
    $st = db()->prepare("SELECT * FROM pedidos WHERE id=?"); $st->execute([$id]);
    $p = $st->fetch();
    if (!$p) json_out(['erro' => 'Pedido não encontrado'], 404);
    if ($p['status'] === 'pendente' && $p['stripe_session']) {
        try { aplicar_sessao(stripe('GET', '/v1/checkout/sessions/' . $p['stripe_session'])); } catch (Throwable $e) {}
        $st->execute([$id]); $p = $st->fetch();
    }
    json_out(['id' => (int)$p['id'], 'status' => $p['status'], 'total' => $p['total_centavos'] / 100,
        'codigo_rastreio' => $p['codigo_rastreio'], 'transportadora' => $p['transportadora'],
        'itens' => json_decode($p['itens_json'] ?: '[]', true), 'criado_em' => $p['criado_em']]);
} catch (Throwable $e) { json_out(['erro' => $e->getMessage()], 500); }
