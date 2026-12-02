<?php
require __DIR__ . '/lib.php';
// GET -> diagnóstico do servidor, mostrado na tela "Status do servidor" do app.
$checks = [];
function chk(string $nome, bool $ok, string $detalhe, bool $obrigatorio = true): void {
    global $checks;
    $checks[] = ['nome' => $nome, 'ok' => $ok, 'detalhe' => $detalhe, 'obrigatorio' => $obrigatorio];
}

chk('PHP', true, 'versão ' . PHP_VERSION);
chk('Extensão cURL', extension_loaded('curl'), extension_loaded('curl')
    ? 'ativa' : 'DESATIVADA: no XAMPP, abra php.ini e tire o ";" de extension=curl, depois reinicie o Apache');

try {
    $n = db()->query("SELECT COUNT(*) AS n FROM pedidos")->fetch()['n'];
    db()->query("SELECT COUNT(*) FROM assinaturas"); db()->query("SELECT COUNT(*) FROM rastreio_eventos");
    $tipo = str_starts_with(db_dsn_usado(), 'sqlite') ? 'SQLite (arquivo local)' : 'MySQL';
    chk('Banco de dados', true, "$tipo conectado, tabelas ok ($n pedidos)");
} catch (Throwable $e) {
    chk('Banco de dados', false, 'falhou: ' . $e->getMessage() . ' (DSN: ' . db_dsn_usado() . ')');
}

$sk = cfg('stripe_secret');
$configurada = (bool)preg_match('/^(sk|rk)_(test|live)_[A-Za-z0-9]{10,}$/', $sk);
chk('Chave do Stripe', $configurada, $configurada
    ? (str_contains($sk, '_test_') ? 'chave de TESTE configurada' : 'chave REAL (live) configurada')
    : 'não configurada: coloque sua chave sk_test_... em config.php (dashboard.stripe.com/test/apikeys)');

if ($configurada && extension_loaded('curl')) {
    try {
        stripe('GET', '/v1/balance');
        chk('Stripe responde', true, 'chave aceita pelo Stripe');
    } catch (Throwable $e) {
        chk('Stripe responde', false, $e->getMessage());
    }
}

$wh = cfg('stripe_webhook');
chk('Webhook (opcional)', str_starts_with($wh, 'whsec_') && !str_contains($wh, 'COLE'),
    str_contains($wh, 'COLE') ? 'não configurado: sem ele o app confirma o pagamento consultando o Stripe direto (funciona igual)'
                              : 'segredo configurado', false);

$prov = cfg('rastreio_provider');
chk('Rastreio', true, $prov === 'demo' ? 'modo demo (linha do tempo simulada)' : "provedor: $prov", false);

$ok = true;
foreach ($checks as $c) if ($c['obrigatorio'] && !$c['ok']) $ok = false;
json_out(['ok' => $ok, 'servidor' => 'olfy', 'checks' => $checks]);
