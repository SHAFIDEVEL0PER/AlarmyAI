#!/bin/bash
# ============================================================
# NoMercy Backend - View Logs Script
# ============================================================

echo "NoMercy Backend Logs"
echo "===================="
echo ""
echo "1. System logs (journalctl):"
echo "   sudo journalctl -u nomercy-backend -f"
echo ""
echo "2. Application logs:"
echo "   tail -f /opt/nomercy-backend/logs/nomercy.log"
echo ""
echo "Select option (1 or 2):"
read option

case $option in
    1)
        sudo journalctl -u nomercy-backend -f
        ;;
    2)
        tail -f /opt/nomercy-backend/logs/nomercy.log
        ;;
    *)
        echo "Invalid option"
        exit 1
        ;;
esac
