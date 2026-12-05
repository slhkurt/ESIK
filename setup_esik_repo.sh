#!/usr/bin/env bash
set -Eeuo pipefail
ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
BASE="$ROOT/ESIK"
paths=(android/app/src/main/java/com/esik/app/{core/{common,model,designsystem,database/{entity,dao},datastore,network,notifications,location,retention,audio},domain/{repository,usecase},data/{repository,remote,local},feature/{home,category,search,article,timeline,comments,location,bookmarks,settings,audio,onboarding},service,worker,widget,di} android/app/src/main/res/{xml,values,drawable,layout} android/app/src/test/java/com/esik/app/{core,data,domain,feature} android/app/src/androidTest/java/com/esik/app backend docs)
for p in "${paths[@]}"; do mkdir -p "$BASE/$p"; done
touch "$BASE/android/.gitkeep" "$BASE/backend/.gitkeep"
printf 'EŞİK dizin ağacı oluşturuldu: %s\n' "$BASE"
printf 'Actions workflow yolu: %s/.github/workflows/esik_fetch_news.yml\n' "$ROOT"