#!/bin/sh
# 데모용 상품 데이터(브랜드 3, 상품 12, 옵션 96)를 넣는다. 빈 볼륨에서 처음 시작할 때 한 번만 실행된다.
# 시드 SQL은 확인 후 직접 COMMIT하도록 COMMIT 없이 끝나므로, 여기서만 COMMIT을 덧붙인다.
{ cat /seed/dev-seed.sql; echo "COMMIT;"; } | mysql -uroot -p"$MYSQL_ROOT_PASSWORD" "$MYSQL_DATABASE"
