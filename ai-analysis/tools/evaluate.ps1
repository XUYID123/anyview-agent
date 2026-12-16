param(
    [int]$Repetitions = 3,
    [int]$Concurrency = 1,
    [string]$Resume = '',
    [switch]$RuleOnly,
    [switch]$ContractsOnly
)
# 使用脚本所在目录确定服务和Python路径，不要求手动激活虚拟环境。
$evaluationService = Split-Path -Parent $PSScriptRoot
$evaluationPython = Join-Path $evaluationService '.venv\Scripts\python.exe'
$evaluationArguments = @('-m', 'app.evaluation.run', '--repetitions', "$Repetitions", '--concurrency', "$Concurrency")
if ($Resume) { $evaluationArguments += @('--resume', $Resume) }
if ($RuleOnly) { $evaluationArguments += '--rule-only' }
if ($ContractsOnly) { $evaluationArguments += '--contracts-only' }
$env:PYTHONIOENCODING = 'utf-8'
Push-Location -LiteralPath $evaluationService
try {
    & $evaluationPython @evaluationArguments
    exit $LASTEXITCODE
} finally {
    Pop-Location
}
