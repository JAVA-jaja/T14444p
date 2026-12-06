# Re-export the real data that SeedDataLoader puts into an empty database (src/main/resources/seed-data/).
# Run from the backend folder after editing data in the app:  powershell -ExecutionPolicy Bypass -File scripts\export-seed-data.ps1
# Reads the MongoDB container of compose.yaml. Only folders that already exist are exported (a branch without a system skips it).
param(
  [string]$Container = "plant-rights-mongodb",
  [string]$Database = "plant_rights_v2",
  [string]$User = "T14DB",
  [string]$Password = "T14MongoDB"
)
$ErrorActionPreference = "Stop"
[Console]::OutputEncoding = [System.Text.Encoding]::UTF8   # docker output is UTF-8 (Thai text)
$root = Join-Path $PSScriptRoot "..\src\main\resources\seed-data"
# folder -> collections (search history, check history and the shared plant tables are left out on purpose)
$sets = [ordered]@{
  "plant-check"    = @{ prefix = "plant\."; tables = @("rules", "rule_versions", "rule_scopes", "rule_documents", "required_documents", "legal_references") }
  "law-repository" = @{ prefix = "law\.";   tables = @("laws", "law_versions", "law_summaries", "topics", "law_topics", "law_plants", "revision_history", "verification_history") }
}
$utf8 = New-Object System.Text.UTF8Encoding($false)
foreach ($folder in $sets.Keys) {
  $dir = Join-Path $root $folder
  if (-not (Test-Path $dir)) { continue }
  foreach ($t in $sets[$folder].tables) {
    $json = docker exec $Container mongoexport --quiet -u $User -p $Password --authenticationDatabase admin -d $Database -c $t --jsonArray --pretty --sort '{"_id":1}'
    if ($LASTEXITCODE -ne 0) { throw "export of $t failed" }
    [System.IO.File]::WriteAllText((Join-Path $dir "$t.json"), (($json -join "`r`n") + "`r`n"), $utf8)
  }
  $p = $sets[$folder].prefix
  $seq = docker exec $Container mongosh --quiet -u $User -p $Password --authenticationDatabase admin $Database --eval "print(JSON.stringify(db.app_sequences.find({_id:/^$p/}).sort({_id:1}).toArray(),null,'\t'))"
  if ($LASTEXITCODE -ne 0) { throw "export of app_sequences failed" }
  [System.IO.File]::WriteAllText((Join-Path $dir "app_sequences.json"), (($seq -join "`r`n") + "`r`n"), $utf8)
  Write-Host "$folder exported"
}
