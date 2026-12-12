() => {
  const c = document.querySelector('canvas');
  const sleep = (ms) => new Promise((r) => setTimeout(r, ms));
  const fire = (t, x, y) => {
    const o = { clientX: x, clientY: y, bubbles: true, cancelable: true, button: 0, buttons: t === 'up' ? 0 : 1, pointerId: 1, pointerType: 'mouse', isPrimary: true };
    c.dispatchEvent(new PointerEvent('pointer' + t, o));
    c.dispatchEvent(new MouseEvent('mouse' + t, o));
  };
  window.__sleep = sleep;
  window.__move = async (x, y) => { fire('move', x, y); await sleep(300); };
  window.__click = async (x, y) => { fire('move', x, y); await sleep(80); fire('down', x, y); await sleep(80); fire('up', x, y); await sleep(80); };
  window.__drag = async (x1, y1, x2, y2) => {
    fire('move', x1, y1); await sleep(80); fire('down', x1, y1); await sleep(120);
    for (let i = 1; i <= 20; i++) { fire('move', x1 + (x2 - x1) * i / 20, y1 + (y2 - y1) * i / 20); await sleep(25); }
    await sleep(120); fire('up', x2, y2); await sleep(80);
  };
  window.__waitEvent = async (code, after, ms = 8000) => {
    const t = Date.now();
    while (Date.now() - t < ms) {
      const e = window.__crm.events.slice(after).find((x) => x.code === code);
      if (e) return e;
      await sleep(250);
    }
    return null;
  };
  window.__hand = (me) => {
    const events = window.__crm.events;
    const sync = events.map((e) => e.code).lastIndexOf('GAME_SYNC');
    const hand = sync >= 0 ? [...(events[sync].details.hand || [])] : [];
    for (const e of events.slice(sync + 1)) {
      const d = e.details;
      if (e.code === 'PLAYER_RECEIVE_CARD' && d.targetCard && d.targetPlayer && d.targetPlayer.code === me) hand.push(d.targetCard);
      if ((e.code === 'PLAYER_PUT_CARD' || e.code === 'PLAYER_EQUIP_CARD') && d.sourcePlayer && d.sourcePlayer.code === me) {
        const i = hand.findIndex((h) => h.catalogCode.code === d.sourceCard.catalogCode.code && h.catalogCode.type === d.sourceCard.catalogCode.type);
        if (i >= 0) hand.splice(i, 1);
      }
    }
    return hand;
  };
  return 'ready';
}
