#!/usr/bin/env bash
# Comprueba que los dos microservicios responden y que el flujo completo funciona (usa datos reales de la base).
# Uso:  USUARIOS_URL=https://mpaz-usuarios.onrender.com TICKETS_URL=https://mpaz-tickets.onrender.com ./probar_api.sh
#       (en local: USUARIOS_URL=http://localhost:8081 TICKETS_URL=http://localhost:8082)
# CLAVE: clave de los usuarios iniciales (por defecto 1234). Crea UN ticket de prueba y lo ELIMINA al final.
# Importante: ejecutelo DESPUES de migrar los datos locales de la app, o al menos confirme que borro su ticket de prueba.
set -e
U=${USUARIOS_URL:?Falta USUARIOS_URL}; T=${TICKETS_URL:?Falta TICKETS_URL}; CLAVE=${CLAVE:-1234}
token() { curl -s -X POST "$U/api/auth/login" -H 'Content-Type: application/json' \
          -d "{\"usuario\":\"$1\",\"clave\":\"$CLAVE\"}" | sed -n 's/.*"token":"\([^"]*\)".*/\1/p'; }
echo "1) Salud:";   curl -s "$U/salud"; echo; curl -s "$T/salud"; echo
echo "2) Login incorrecto (debe dar 401):"
curl -s -o /dev/null -w "   HTTP %{http_code}\n" -X POST "$U/api/auth/login" -H 'Content-Type: application/json' -d '{"usuario":"ana","clave":"mala"}'
ADMIN=$(token admin); ANA=$(token ana)
[ -n "$ADMIN" ] && [ -n "$ANA" ] && echo "3) Login correcto: tokens obtenidos" || { echo "FALLO: no se obtuvo el token"; exit 1; }
echo "4) Usuarios:";  curl -s "$U/api/usuarios" -H "Authorization: Bearer $ANA" | head -c 400; echo
echo "5) Sin token (debe dar 401):"
curl -s -o /dev/null -w "   HTTP %{http_code}\n" "$T/api/tickets"
echo "6) Ana crea un ticket:"
CREADO=$(curl -s -X POST "$T/api/tickets" -H "Authorization: Bearer $ANA" -H 'Content-Type: application/json' \
  -d '{"titulo":"Prueba de conexion","descripcion":"Ticket de prueba del backend","categoria":"OTRA","subcategoria":"Otra","ubicacion":"Patio","fotos":[]}')
ID=$(echo "$CREADO" | sed -n 's/^{"id":\([0-9]*\).*/\1/p')
if [ -z "$ID" ]; then
  echo "FALLO: no se pudo crear el ticket. Respuesta COMPLETA del servidor:"
  echo "$CREADO"
  echo "Revise los Logs de mpaz-tickets en Render y que las tablas del esquema tickets existan en Neon."
  exit 1
fi
echo "   Ticket creado con id $ID"
echo "7) Ana intenta priorizar (debe dar 403):"
curl -s -o /dev/null -w "   HTTP %{http_code}\n" -X PATCH "$T/api/tickets/$ID/prioridad" -H "Authorization: Bearer $ANA" -H 'Content-Type: application/json' -d '{"categoria":"OTRA","prioridad":"BAJA"}'
echo "8) El administrador prioriza y asigna a Pedro (id 4):"
curl -s -o /dev/null -w "   prioridad HTTP %{http_code}\n" -X PATCH "$T/api/tickets/$ID/prioridad" -H "Authorization: Bearer $ADMIN" -H 'Content-Type: application/json' -d '{"categoria":"OTRA","prioridad":"BAJA"}'
curl -s -o /dev/null -w "   asignacion HTTP %{http_code}\n" -X PATCH "$T/api/tickets/$ID/asignacion" -H "Authorization: Bearer $ADMIN" -H 'Content-Type: application/json' -d '{"responsableId":4}'
echo "9) El administrador ELIMINA el ticket de prueba (debe dar 204; asi no ocupa un id ni un codigo):"
curl -s -o /dev/null -w "   HTTP %{http_code}\n" -X DELETE "$T/api/tickets/$ID" -H "Authorization: Bearer $ADMIN"
echo "Listo. Si todo salió como se indica, Android y Spring Boot pueden comunicarse."
