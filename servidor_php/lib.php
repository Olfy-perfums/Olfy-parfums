<?php
$CFG = require __DIR__ . '/config.php';

function cfg($k) { global $CFG; return $CFG[$k]; }

/** Caminho do arquivo SQLite: usa a pasta do servidor e, se ela não aceitar gravação, a pasta temporária. */
function sqlite_dsn(string $dsn = 'sqlite:auto'): string {
    $arq = trim(substr($dsn, 7));
    if ($arq === '' || $arq === 'auto') $arq = __DIR__ . '/olfy.db';
    $arq = str_replace('\\', '/', $arq);
    $dir = dirname($arq);
    if (!is_dir($dir) || !is_writable($dir) || (file_exists($arq) && !is_writable($arq))) {
        $arq = rtrim(str_replace('\\', '/', sys_get_temp_dir()), '/') . '/olfy.db';
    }
    return 'sqlite:' . $arq;
}

function db_dsn_usado(): string {
    global $DB_DSN_USADO;
    return $DB_DSN_USADO ?? cfg('db_dsn');
}

function db(): PDO {
    global $DB_DSN_USADO;
    static $pdo = null;
    if ($pdo) return $pdo;
    $opts = [PDO::ATTR_ERRMODE => PDO::ERRMODE_EXCEPTION, PDO::ATTR_DEFAULT_FETCH_MODE => PDO::FETCH_ASSOC];
    $dsn = cfg('db_dsn');
    if (str_starts_with($dsn, 'sqlite')) $dsn = sqlite_dsn($dsn);
    try {
        $pdo = new PDO($dsn, cfg('db_user'), cfg('db_pass'), $opts);
    } catch (Throwable $e) {
        // MySQL indisponível: para testes locais, cai para um arquivo SQLite
        if (str_starts_with($dsn, 'sqlite')) throw $e;
        $dsn = sqlite_dsn('sqlite:auto');
        $pdo = new PDO($dsn, null, null, $opts);
    }
    $DB_DSN_USADO = $dsn;
    $usaSqlite = str_starts_with($dsn, 'sqlite');
    if ($usaSqlite) { // só para testes locais
        $pdo->exec("CREATE TABLE IF NOT EXISTS pedidos (id INTEGER PRIMARY KEY AUTOINCREMENT, email TEXT, total_centavos INT, status TEXT DEFAULT 'pendente', stripe_session TEXT, itens_json TEXT, endereco TEXT, codigo_rastreio TEXT, transportadora TEXT, criado_em TEXT, pago_em TEXT)");
        $pdo->exec("CREATE TABLE IF NOT EXISTS assinaturas (id INTEGER PRIMARY KEY AUTOINCREMENT, email TEXT, plano TEXT, status TEXT DEFAULT 'pendente', stripe_session TEXT, stripe_subscription TEXT, criado_em TEXT)");
        $pdo->exec("CREATE TABLE IF NOT EXISTS rastreio_eventos (id INTEGER PRIMARY KEY AUTOINCREMENT, pedido_id INT, data TEXT, status TEXT, local TEXT)");
    }
    return $pdo;
}

function agora(): string { return date('Y-m-d H:i:s'); }

function json_out($data, int $code = 200): void {
    http_response_code($code);
    header('Content-Type: application/json; charset=utf-8');
    echo json_encode($data, JSON_UNESCAPED_UNICODE);
    exit;
}

function entrada(): array {
    $raw = file_get_contents('php://input');
    $j = json_decode($raw, true);
    return is_array($j) ? $j : $_POST;
}

/** Chamada à API do Stripe (form-encoded, auth Bearer). */
function stripe(string $metodo, string $caminho, array $params = []): array {
    $ch = curl_init(cfg('stripe_base') . $caminho);
    $opts = [
        CURLOPT_RETURNTRANSFER => true,
        CURLOPT_TIMEOUT => 25,
        CURLOPT_HTTPHEADER => ['Authorization: Bearer ' . cfg('stripe_secret')],
        CURLOPT_CUSTOMREQUEST => $metodo,
    ];
    if ($metodo === 'GET') {
        if ($params) curl_setopt($ch, CURLOPT_URL, cfg('stripe_base') . $caminho . '?' . http_build_query($params));
    } else {
        $opts[CURLOPT_POSTFIELDS] = http_build_query($params);
    }
    curl_setopt_array($ch, $opts);
    $resp = curl_exec($ch);
    $http = curl_getinfo($ch, CURLINFO_HTTP_CODE);
    $err = curl_error($ch);
    curl_close($ch);
    if ($resp === false) throw new RuntimeException("Falha de rede com o Stripe: $err");
    $j = json_decode($resp, true) ?: [];
    if ($http >= 400) throw new RuntimeException($j['error']['message'] ?? "Stripe HTTP $http");
    return $j;
}

/** Marca pedido/assinatura conforme a sessão do Checkout (usada pelo webhook e pela consulta direta). */
function aplicar_sessao(array $s): void {
    $sid = $s['id'] ?? '';
    if (!$sid) return;
    // 'paid' = cartão aprovado; 'no_payment_required' = assinatura com período de teste
    $pago = in_array($s['payment_status'] ?? '', ['paid', 'no_payment_required'], true);
    if (!$pago) return;
    $pdo = db();
    $pdo->prepare("UPDATE pedidos SET status='pago', pago_em=? WHERE stripe_session=? AND status<>'pago'")->execute([agora(), $sid]);
    if (cfg('rastreio_provider') === 'demo') {   // no modo demo geramos um código de rastreio fictício
        $st = $pdo->prepare("SELECT id FROM pedidos WHERE stripe_session=? AND (codigo_rastreio IS NULL OR codigo_rastreio='')");
        $st->execute([$sid]);
        foreach ($st->fetchAll() as $row) {
            $pdo->prepare("UPDATE pedidos SET codigo_rastreio=?, transportadora='Correios (simulado)' WHERE id=?")
                ->execute([sprintf('OLF%06dBR', $row['id']), $row['id']]);
        }
    }
    $sub = is_string($s['subscription'] ?? null) ? $s['subscription'] : '';
    $pdo->prepare("UPDATE assinaturas SET status='ativa', stripe_subscription=? WHERE stripe_session=? AND status='pendente'")->execute([$sub, $sid]);
}

$PLANOS = [
    'essencial' => ['nome' => 'Clube Olfy Essencial', 'centavos' => 3990,  'desc' => '1 decant de 5ml por mês + 5% de desconto'],
    'premium'   => ['nome' => 'Clube Olfy Premium',   'centavos' => 7990,  'desc' => '2 decants de 10ml por mês + 10% de desconto + frete grátis'],
    'luxo'      => ['nome' => 'Clube Olfy Luxo',      'centavos' => 14990, 'desc' => 'Frasco de 30ml por mês + 15% de desconto + acesso antecipado'],
];

/** Normaliza rastreio para [{data,status,local}] (mais recente primeiro). */
function rastrear(array $pedido): array {
    $prov = cfg('rastreio_provider');
    $codigo = $pedido['codigo_rastreio'] ?? '';
    if ($prov === 'linketrack' && $codigo) {
        $url = cfg('linketrack_base') . '/track/json?' . http_build_query([
            'user' => cfg('linketrack_user'), 'token' => cfg('linketrack_token'), 'codigo' => $codigo]);
        $ch = curl_init($url);
        curl_setopt_array($ch, [CURLOPT_RETURNTRANSFER => true, CURLOPT_TIMEOUT => 20]);
        $resp = curl_exec($ch);
        curl_close($ch);
        $j = json_decode((string)$resp, true);
        $out = [];
        foreach (($j['eventos'] ?? []) as $e) {
            $out[] = ['data' => trim(($e['data'] ?? '') . ' ' . ($e['hora'] ?? '')),
                      'status' => $e['status'] ?? '', 'local' => $e['local'] ?? ''];
        }
        return $out;
    }
    if ($prov === 'manual' || ($prov !== 'demo')) {
        $st = db()->prepare("SELECT data,status,local FROM rastreio_eventos WHERE pedido_id=? ORDER BY data DESC, id DESC");
        $st->execute([$pedido['id']]);
        return $st->fetchAll();
    }
    // DEMO: linha do tempo simulada, avança 1 etapa a cada 2 minutos após o pagamento
    if (($pedido['status'] ?? '') !== 'pago') return [];
    $base = strtotime($pedido['pago_em'] ?: $pedido['criado_em']);
    $etapas = [
        ['Pedido confirmado', 'Olfy'],
        ['Pedido separado e embalado', 'Centro de distribuição - São Paulo/SP'],
        ['Objeto postado', 'Agência dos Correios - São Paulo/SP'],
        ['Objeto em trânsito', 'Unidade de tratamento - Campinas/SP'],
        ['Objeto saiu para entrega', 'Unidade de distribuição - sua cidade'],
        ['Objeto entregue', 'Endereço do destinatário'],
    ];
    $passo = (int) floor((time() - $base) / 120);
    $out = [];
    foreach ($etapas as $i => [$st, $loc]) {
        if ($i <= $passo) $out[] = ['data' => date('Y-m-d H:i', $base + $i * 120), 'status' => $st, 'local' => $loc];
    }
    return array_reverse($out);
}
