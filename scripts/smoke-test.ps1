
# Teste de fumaça do SGMD (PowerShell)
# Pré-requisito: aplicação em execução em http://localhost:8080 com a carga inicial habilitada.
# Uso:  powershell -ExecutionPolicy Bypass -File scripts/smoke-test.ps1

$ErrorActionPreference = "Stop"
$base = "http://localhost:8080"

function Login([string]$email, [string]$senha) {
    $sessao = New-Object Microsoft.PowerShell.Commands.WebRequestSession
    $null = Invoke-RestMethod "$base/api/auth/login" -Method Post `
        -Body (@{ email = $email; password = $senha } | ConvertTo-Json) `
        -ContentType "application/json" -WebSession $sessao
    return $sessao
}

function EsperaErro([scriptblock]$acao, [int]$statusEsperado, [string]$descricao) {
    try {
        & $acao
    } catch {
        $resposta = $_.Exception.Response
        if (-not $resposta) { throw "FALHOU: $descricao (erro de rede: $($_.Exception.Message))" }
        $status = [int]$resposta.StatusCode
        if ($status -ne $statusEsperado) {
            throw "FALHOU: $descricao (esperado $statusEsperado, recebido $status)"
        }
        Write-Host "OK: $descricao (HTTP $status)"
        return
    }
    throw "FALHOU: $descricao (operação deveria ter sido bloqueada)"
}

Write-Host "== Login dos quatro perfis =="
$professor = Login "professor@sgmd.edu.br" "professor123"
$gestor = Login "gestor@sgmd.edu.br" "gestor123"
$almoxarife = Login "almoxarife@sgmd.edu.br" "almoxarife123"
$admin = Login "admin@sgmd.edu.br" "admin123"
Write-Host "OK: perfis autenticados"

Write-Host "== Dashboard e catálogo =="
$dashboard = Invoke-RestMethod "$base/api/relatorios/dashboard" -WebSession $admin
if ($dashboard.indicadores.totalMateriais -lt 1) { throw "FALHOU: catálogo vazio" }
$materiais = Invoke-RestMethod "$base/api/materiais" -WebSession $professor
$material = $materiais | Where-Object { $_.quantidadeAtual -gt 3 } | Select-Object -First 1
if (-not $material) { throw "FALHOU: nenhum material com saldo para o teste" }
Write-Host "OK: material de teste $($material.codigo) com saldo $($material.quantidadeAtual)"

Write-Host "== Permissões do requisitante =="
$sufixo = Get-Date -Format "HHmmssfff"
$corpo = @{
    turmaDestino = "Turma QA $sufixo"
    finalidade = "Teste de fumaça $sufixo"
    itens = @(@{ materialId = $material.id; quantidade = 1 })
} | ConvertTo-Json -Depth 5

$requisicao = Invoke-RestMethod "$base/api/requisicoes" -Method Post -Body $corpo `
    -ContentType "application/json" -WebSession $professor
if ($requisicao.status -ne "PENDENTE") { throw "FALHOU: requisição não iniciou pendente" }
Write-Host "OK: requisição $($requisicao.protocolo) criada"

EsperaErro { Invoke-RestMethod "$base/api/requisicoes/$($requisicao.id)/aprovar" -Method Post -WebSession $professor } 403 "requisitante não aprova"
EsperaErro { Invoke-RestMethod "$base/api/relatorios/estoque" -WebSession $professor } 403 "requisitante não acessa relatórios"

Write-Host "== Fluxo de aprovação e entrega =="
$aprovada = Invoke-RestMethod "$base/api/requisicoes/$($requisicao.id)/aprovar" -Method Post -WebSession $gestor
if ($aprovada.status -ne "APROVADA") { throw "FALHOU: gestor não aprovou" }
Write-Host "OK: gestor aprovou"

EsperaErro {
    Invoke-RestMethod "$base/api/estoque/entradas" -Method Post `
        -Body (@{ materialId = $material.id; quantidade = 1; origem = "QA" } | ConvertTo-Json) `
        -ContentType "application/json" -WebSession $gestor
} 403 "gestor não movimenta estoque"

$aprovada = Invoke-RestMethod "$base/api/requisicoes/$($requisicao.id)" -WebSession $gestor
$itens = @($aprovada.itens | ForEach-Object { @{ itemId = $_.id; quantidade = $_.quantidadeSolicitada } })
$entrega = @{
    recebedorNome = "Recebedor QA"
    recebedorDocumento = "12345678901"
    itens = $itens
} | ConvertTo-Json -Depth 5

$entregue = Invoke-RestMethod "$base/api/requisicoes/$($requisicao.id)/distribuir" -Method Post `
    -Body $entrega -ContentType "application/json" -WebSession $almoxarife
if ($entregue.status -ne "ENTREGUE") { throw "FALHOU: almoxarife não registrou a entrega" }
if ($entregue.distribuicao.recebedorDocumento -notmatch "\*{3}") {
    throw "FALHOU: documento do recebedor não foi mascarado"
}
Write-Host "OK: entrega registrada e documento mascarado ($($entregue.distribuicao.recebedorDocumento))"

Write-Host "== Regra de saldo não negativo =="
EsperaErro {
    Invoke-RestMethod "$base/api/estoque/saidas" -Method Post `
        -Body (@{ materialId = $material.id; quantidade = 999999; motivo = "QA" } | ConvertTo-Json) `
        -ContentType "application/json" -WebSession $almoxarife
} 409 "saída acima do saldo é bloqueada"

Write-Host "== Auditoria e relatórios =="
$auditorias = Invoke-RestMethod "$base/api/auditorias" -WebSession $admin
if ($auditorias.Count -lt 1) { throw "FALHOU: auditoria vazia" }
Write-Host "OK: $($auditorias.Count) registros de auditoria"

$turmas = Invoke-RestMethod "$base/api/relatorios/consumo-turma" -WebSession $gestor
Write-Host "OK: consumo por turma retornou $($turmas.itens.Count) linha(s)"

$pdf = Join-Path $env:TEMP "sgmd-smoke.pdf"
Invoke-WebRequest "$base/api/relatorios/pdf?tipo=estoque" -WebSession $gestor -OutFile $pdf
$bytes = [System.IO.File]::ReadAllBytes($pdf)
if ($bytes.Length -lt 100 -or $bytes[0] -ne 0x25) { throw "FALHOU: PDF inválido" }
Write-Host "OK: PDF gerado ($($bytes.Length) bytes)"

Write-Host ""
Write-Host "TODOS OS TESTES DE FUMAÇA PASSARAM."
