<?php
require __DIR__ . '/lib.php';
// POST {id, email}
try {
    $in = entrada();
    $st = db()->prepare("SELECT * FROM assinaturas WHERE id=? AND email=?");
    $st->execute([(int)($in['id'] ?? 0), trim($in['email'] ?? '')]);
    $a = $st->fetch();
    if (!$a) json_out(['erro' => 'Assinatura não encontrada'], 404);
    if ($a['status'] === 'ativa' && $a['stripe_subscription']) stripe('DELETE', '/v1/subscriptions/' . $a['stripe_subscription']);
    db()->prepare("UPDATE assinaturas SET status='cancelada' WHERE id=?")->execute([$a['id']]);
    json_out(['status' => 'cancelada']);
} catch (Throwable $e) { json_out(['erro' => $e->getMessage()], 500); }
