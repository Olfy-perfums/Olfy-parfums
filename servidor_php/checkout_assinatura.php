<?php
require __DIR__ . '/lib.php';
// POST {email, plano: essencial|premium|luxo} -> {assinatura_id, url}
try {
    $in = entrada();
    $email = trim($in['email'] ?? '');
    $plano = $in['plano'] ?? '';
    if (!filter_var($email, FILTER_VALIDATE_EMAIL)) json_out(['erro' => 'E-mail inválido'], 400);
    if (!isset($PLANOS[$plano])) json_out(['erro' => 'Plano inválido'], 400);
    $p = $PLANOS[$plano];

    $pdo = db();
    $pdo->prepare("INSERT INTO assinaturas (email,plano,status,criado_em) VALUES (?,?,?,?)")
        ->execute([$email, $plano, 'pendente', agora()]);
    $id = (int)$pdo->lastInsertId();

    $s = stripe('POST', '/v1/checkout/sessions', [
        'mode' => 'subscription',
        'customer_email' => $email,
        'client_reference_id' => 'sub' . $id,
        'line_items' => [[
            'quantity' => 1,
            'price_data' => ['currency' => 'brl', 'unit_amount' => $p['centavos'],
                'recurring' => ['interval' => 'month'],
                'product_data' => ['name' => $p['nome'], 'description' => $p['desc']]],
        ]],
        'success_url' => cfg('base_url') . '/retorno.php?ok=1&assinatura=' . $id,
        'cancel_url'  => cfg('base_url') . '/retorno.php?ok=0&assinatura=' . $id,
        'metadata' => ['assinatura_id' => (string)$id, 'plano' => $plano],
    ]);
    $pdo->prepare("UPDATE assinaturas SET stripe_session=? WHERE id=?")->execute([$s['id'], $id]);
    json_out(['assinatura_id' => $id, 'url' => $s['url']]);
} catch (Throwable $e) {
    json_out(['erro' => $e->getMessage()], 500);
}
