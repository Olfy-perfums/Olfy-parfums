<?php
require __DIR__ . '/lib.php';
// Configure no Stripe: stripe listen --forward-to localhost/olfy/webhook.php
$payload = file_get_contents('php://input');
$hdr = $_SERVER['HTTP_STRIPE_SIGNATURE'] ?? '';
$t = ''; $sigs = [];
foreach (explode(',', $hdr) as $part) {
    [$k, $v] = array_pad(explode('=', trim($part), 2), 2, '');
    if ($k === 't') $t = $v; if ($k === 'v1') $sigs[] = $v;
}
$esperada = hash_hmac('sha256', $t . '.' . $payload, cfg('stripe_webhook'));
$ok = $t !== '' && abs(time() - (int)$t) < 600;
$valida = false;
foreach ($sigs as $s) if (hash_equals($esperada, $s)) $valida = true;
if (!$ok || !$valida) json_out(['erro' => 'Assinatura inválida'], 400);

$ev = json_decode($payload, true);
$obj = $ev['data']['object'] ?? [];
try {
    switch ($ev['type'] ?? '') {
        case 'checkout.session.completed':
        case 'checkout.session.async_payment_succeeded':
            aplicar_sessao($obj); break;
        case 'customer.subscription.deleted':
            db()->prepare("UPDATE assinaturas SET status='cancelada' WHERE stripe_subscription=?")->execute([$obj['id'] ?? '']);
            break;
    }
    json_out(['recebido' => true]);
} catch (Throwable $e) { json_out(['erro' => $e->getMessage()], 500); }
