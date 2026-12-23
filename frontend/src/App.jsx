import { useCallback, useEffect, useMemo, useState } from 'react';

const categories = ['All Items', 'Staples & Grains', 'Oils & Spices', 'Dairy & Ghee', 'Beverages & Packaged'];
const tabs = [
  ['new', 'New Order (POS)'],
  ['orders', 'Order History'],
  ['khata', 'Customer Khata (Credit)'],
  ['audit', 'Inventory & GST Audit'],
  ['stock', 'Stock & Product Profit'],
];

let csrfToken = '';

async function request(path, options = {}) {
  const method = (options.method || 'GET').toUpperCase();
  if (!['GET', 'HEAD', 'OPTIONS'].includes(method)) {
    const csrfResponse = await fetch('/api/auth/csrf', { credentials: 'include' });
    if (!csrfResponse.ok) throw new Error('Unable to prepare a secure request. Please refresh the page.');
    csrfToken = (await csrfResponse.json()).token;
  }
  const response = await fetch(path, {
    headers: { 'Content-Type': 'application/json', ...(csrfToken ? { 'X-XSRF-TOKEN': csrfToken } : {}), ...(options.headers || {}) },
    credentials: 'include',
    ...options,
  });
  const contentType = response.headers.get('content-type') || '';
  const body = contentType.includes('application/json') ? await response.json() : await response.text();
  if (!response.ok) throw new Error(body?.error || `Request failed (${response.status})`);
  return body;
}

const money = (value) => `₹${Number(value || 0).toFixed(2)}`;

export default function App() {
  const [owner, setOwner] = useState(null);
  const [ownerRegistered, setOwnerRegistered] = useState(false);
  const [authChecked, setAuthChecked] = useState(false);
  const [tab, setTab] = useState('new');
  const [products, setProducts] = useState([]);
  const [customers, setCustomers] = useState([]);
  const [settlements, setSettlements] = useState([]);
  const [orders, setOrders] = useState([]);
  const [summary, setSummary] = useState(null);
  const [reconciliation, setReconciliation] = useState(null);
  const [stockDay, setStockDay] = useState(new Date().toLocaleDateString('en-CA'));
  const [profitFrom, setProfitFrom] = useState('');
  const [profitTo, setProfitTo] = useState('');
  const [stockMovements, setStockMovements] = useState([]);
  const [profitRows, setProfitRows] = useState([]);
  const [restockForms, setRestockForms] = useState({});
  const [cart, setCart] = useState({});
  const [coupon, setCoupon] = useState('');
  const [paymentMode, setPaymentMode] = useState('cash');
  const [orderStatus, setOrderStatus] = useState('completed');
  const [customerId, setCustomerId] = useState('');
  const [walkInName, setWalkInName] = useState('');
  const [preview, setPreview] = useState(null);
  const [previewLoading, setPreviewLoading] = useState(false);
  const [message, setMessage] = useState({ text: '', type: '' });
  const [search, setSearch] = useState('');
  const [category, setCategory] = useState('All Items');
  const [ordersSearch, setOrdersSearch] = useState('');
  const [from, setFrom] = useState('');
  const [to, setTo] = useState('');
  const [status, setStatus] = useState('all');
  const [settleId, setSettleId] = useState('');
  const [settleAmount, setSettleAmount] = useState('');
  const [settleMode, setSettleMode] = useState('upi');
  const [settleNote, setSettleNote] = useState('');

  const flash = (text, type = 'ok') => setMessage({ text, type });
  useEffect(() => {
    let active = true;
    Promise.all([
      request('/api/auth/status'),
      request('/api/auth/me').catch(() => null),
    ]).then(([status, currentOwner]) => {
      if (!active) return;
      setOwnerRegistered(status.ownerRegistered);
      setOwner(currentOwner);
      setAuthChecked(true);
    }).catch((error) => {
      if (!active) return;
      setMessage({ text: error.message, type: 'err' });
      setAuthChecked(true);
    });
    return () => { active = false; };
  }, []);

  const loadProducts = useCallback(async () => setProducts(await request('/api/products')), []);
  const loadCustomers = useCallback(async () => {
    const result = await request('/api/customers');
    setCustomers(result.customers);
    setSettlements(result.settlements);
  }, []);
  const loadSummary = useCallback(async () => setSummary(await request('/api/reports/dashboard')), []);
  const loadReconciliation = useCallback(async () => setReconciliation(await request('/api/reports/gst-reconciliation')), []);
  const loadStockReports = useCallback(async () => {
    const profitParams = new URLSearchParams();
    if (profitFrom) profitParams.set('from', profitFrom);
    if (profitTo) profitParams.set('to', profitTo);
    const [daily, profit] = await Promise.all([
      request(`/api/inventory/daily?date=${stockDay}`), request(`/api/inventory/profit?${profitParams}`),
    ]);
    setStockMovements(daily.movements);
    setProfitRows(profit.products);
  }, [stockDay, profitFrom, profitTo]);
  const loadOrders = useCallback(async () => {
    const params = new URLSearchParams({ status, search: ordersSearch, from, to });
    setOrders(await request(`/api/orders?${params}`));
  }, [status, ordersSearch, from, to]);

  useEffect(() => {
    if (!owner) return;
    Promise.all([loadProducts(), loadCustomers(), loadSummary(), loadReconciliation()])
      .catch((error) => flash(error.message, 'err'));
  }, [owner, loadProducts, loadCustomers, loadSummary, loadReconciliation]);

  useEffect(() => {
    const syncTab = () => {
      const selected = window.location.hash.replace('#', '');
      setTab(tabs.some(([key]) => key === selected) ? selected : 'new');
    };
    syncTab();
    window.addEventListener('hashchange', syncTab);
    return () => window.removeEventListener('hashchange', syncTab);
  }, []);

  useEffect(() => {
    if (!owner) return;
    if (tab === 'orders') loadOrders().catch((error) => flash(error.message, 'err'));
    if (tab === 'khata') loadCustomers().catch((error) => flash(error.message, 'err'));
    if (tab === 'audit') Promise.all([loadProducts(), loadReconciliation()]).catch((error) => flash(error.message, 'err'));
    if (tab === 'stock') Promise.all([loadProducts(), loadStockReports()]).catch((error) => flash(error.message, 'err'));
  }, [owner, tab, loadOrders, loadCustomers, loadProducts, loadReconciliation, loadStockReports]);

  async function signOut() {
    try {
      await request('/api/auth/logout', { method: 'POST' });
    } catch {
      // Clear the local workspace even if the session already expired.
    } finally {
      setOwner(null);
      setMessage({ text: '', type: '' });
    }
  }

  const cartItems = useMemo(() => products.flatMap((product) => {
    const qty = Number(cart[product.id] || 0);
    return qty > 0 ? [{ productId: product.id, qty, product }] : [];
  }), [products, cart]);

  useEffect(() => {
    if (!cartItems.length) {
      setPreview(null);
      setPreviewLoading(false);
      return undefined;
    }
    let active = true;
    setPreviewLoading(true);
    const timer = setTimeout(() => {
      request('/api/pricing/preview', {
        method: 'POST',
        body: JSON.stringify({ items: cartItems.map(({ productId, qty }) => ({ productId, qty })), coupon }),
      }).then((result) => {
        if (!active) return;
        setPreview(result);
        setMessage((current) => current.type === 'err' && current.text.includes('403') ? { text: '', type: '' } : current);
      }).catch((error) => {
        if (active) {
          setPreview(null);
          flash(error.message, 'err');
        }
      }).finally(() => { if (active) setPreviewLoading(false); });
    }, 100);
    return () => { active = false; clearTimeout(timer); };
  }, [cartItems, coupon]);

  const visibleProducts = products.filter((product) => {
    const matchesText = !search || `${product.name} ${product.sku} ${product.hsn}`.toLowerCase().includes(search.toLowerCase());
    const matchesCategory = category === 'All Items' || product.category === category;
    return matchesText && matchesCategory;
  });

  function changeQty(product, value) {
    const next = Math.max(0, Math.min(product.sellable, Number.parseInt(value, 10) || 0));
    setCart((current) => ({ ...current, [product.id]: next }));
  }

  function chooseTab(key) {
    setMessage({ text: '', type: '' });
    window.location.hash = key;
    setTab(key);
  }

  async function placeOrder() {
    if (!cartItems.length) return flash('Pick at least one item from the catalog.', 'err');
    if (!preview?.totals || previewLoading) return flash('Wait for the checkout total to finish calculating.', 'err');
    try {
      const result = await request('/api/orders', {
        method: 'POST',
        body: JSON.stringify({
          items: cartItems.map(({ productId, qty }) => ({ productId, qty })),
          customerId: customerId || null,
          customer: walkInName,
          paymentMode,
          status: orderStatus,
          coupon,
        }),
      });
      setCart({}); setCoupon(''); setWalkInName(''); setCustomerId('');
      flash(`Order #${result.id} placed. Ledger total: ${money(result.total)}.`, 'ok');
      await Promise.all([loadProducts(), loadCustomers(), loadSummary(), loadReconciliation()]);
      chooseTab('orders');
    } catch (error) { flash(error.message, 'err'); }
  }

  async function cancelOrder(id) {
    try {
      await request(`/api/orders/${id}/cancel`, { method: 'POST', body: JSON.stringify({ reason: 'Cancelled from order register' }) });
      flash(`Order #${id} cancelled and stock restored.`, 'ok');
      await Promise.all([loadOrders(), loadProducts(), loadCustomers(), loadSummary(), loadReconciliation()]);
    } catch (error) { flash(error.message, 'err'); }
  }

  async function recordSettlement(event) {
    event.preventDefault();
    try {
      await request(`/api/customers/${settleId}/settle`, {
        method: 'POST', body: JSON.stringify({ amount: Number(settleAmount), mode: settleMode, note: settleNote }),
      });
      setSettleAmount(''); setSettleNote('');
      flash('Khata settlement recorded.', 'ok');
      await Promise.all([loadCustomers(), loadSummary()]);
    } catch (error) { flash(error.message, 'err'); }
  }

  async function receiveStock(event, product) {
    event.preventDefault();
    const values = restockForms[product.id] || {};
    try {
      await request(`/api/inventory/products/${product.id}/receive`, {
        method: 'POST', body: JSON.stringify({
          quantity: Number(values.quantity), unitCost: Number(values.unitCost),
          openingUnitCost: values.openingUnitCost === '' || values.openingUnitCost == null ? null : Number(values.openingUnitCost),
        }),
      });
      setRestockForms((current) => ({ ...current, [product.id]: {} }));
      flash(`${product.name}: stock receipt recorded.`, 'ok');
      await Promise.all([loadProducts(), loadStockReports(), loadSummary()]);
    } catch (error) { flash(error.message, 'err'); }
  }

  const reconciliationOk = !reconciliation || reconciliation.mismatchCount === 0;
  const orderCount = summary?.totalOrders ?? orders.length;

  if (!authChecked) return <div className="auth-screen"><div className="auth-card"><div className="brand-logo">SL</div><p>Checking shop owner access…</p></div></div>;
  if (!owner) return <OwnerLogin ownerRegistered={ownerRegistered} onAuthenticated={(currentOwner) => { setOwner(currentOwner); setOwnerRegistered(true); setMessage({ text: '', type: '' }); }} />;

  return (
    <>
      <header className="topbar">
        <div className="topbar-inner">
          <div className="brand">
            <div className="brand-logo">SL</div>
            <div><div className="brand-title">ShopLedger <span className="version-pill">Spring + React</span></div>
              <div className="brand-sub">Corner Shop Kirana &amp; Wholesale · Whitefield, Bengaluru</div></div>
          </div>
          <div className="topbar-meta">
            <span className="meta-chip">GSTIN: 27AAAAA0000A1Z5</span>
            <span className="meta-chip owner-chip">{owner.name} · {owner.email}</span>
            <button className="btn btn-ghost btn-sm signout-button" onClick={signOut}>Sign out</button>
            <button className={`alert-chip ${reconciliationOk ? 'ok' : ''}`} onClick={() => chooseTab('audit')} title="View invoice reconciliation">
              <span className="dot" />
              <span>{reconciliation ? reconciliationOk ? `Invoices & Ledger Balanced (${reconciliation.totalChecked})` : `${reconciliation.mismatchCount} invoice mismatches` : 'Checking GST reconciliation…'}</span>
            </button>
          </div>
        </div>
      </header>

      <main className="container">
        <section className="kpi-grid">
          <Kpi label="Gross Order Revenue" value={money(summary?.grossRevenue)} foot={`GST Collected: ${money(summary?.totalTaxCollected)} · Discounts: ${money(summary?.totalDiscountGiven)}`} />
          <Kpi label="Orders Desk" value={summary?.totalOrders ?? 0} foot={`${summary?.activeOrders ?? 0} active · ${summary?.pendingOrders ?? 0} pending · ${summary?.cancelledOrders ?? 0} cancelled`} />
          <Kpi label="Khata Receivables (Credit Due)" value={money(summary?.khataReceivable)} foot="Across registered retail & wholesale accounts" />
          <Kpi label="Stock & Invoice Audit" value={`${summary?.totalSkus ?? products.length} SKUs`} foot={`${summary?.outOfStock ?? 0} out of stock · ${summary?.lowStock ?? 0} low stock`} />
        </section>

        <nav className="tabs-bar" id="tabs">
          {tabs.map(([key, label]) => (
            <a href={`#${key}`} key={key} onClick={(event) => { event.preventDefault(); chooseTab(key); }} className={`tab-link ${tab === key ? 'active' : ''}`}>
              {label}{key === 'orders' && <span className="tab-badge">{orderCount}</span>}
              {key === 'audit' && <span className={`tab-badge ${reconciliationOk ? 'ok' : 'warn'}`}>{reconciliationOk ? 'OK' : reconciliation?.mismatchCount ?? '!'}</span>}
            </a>
          ))}
        </nav>

        {message.text && <div id="msg" className={message.type}>{message.text}</div>}

        {tab === 'new' && <section id="view-new" className="tab-view">
          <div className="pos-layout">
            <div className="panel">
              <div className="panel-header"><div><h2 className="panel-title">Product Catalog &amp; Stock</h2><p className="panel-desc">Select quantities to add items to the current bill. GST is calculated per HSN slab.</p></div>
                <div className="search-box"><input value={search} onChange={(event) => setSearch(event.target.value)} placeholder="Search item, SKU, or HSN..." /></div>
              </div>
              <div className="category-pills">{categories.map((item) => <button type="button" key={item} onClick={() => setCategory(item)} className={`cat-pill ${category === item ? 'active' : ''}`}>{item}</button>)}</div>
              <div className="table-wrap"><table className="data-table" id="products"><thead><tr><th>SKU / Product</th><th>HSN &amp; GST</th><th className="r">Rate</th><th className="r">Sellable Stock</th><th className="c" style={{ width: 120 }}>Order Qty</th></tr></thead>
                <tbody>{visibleProducts.map((product) => <ProductRow key={product.id} product={product} qty={cart[product.id] || 0} onQty={changeQty} />)}
                  {!visibleProducts.length && <tr><td colSpan="5" className="c" style={{ padding: 24, color: '#64748b' }}>No products match the current filter.</td></tr>}
                </tbody></table></div>
            </div>

            <aside className="panel pos-drawer">
              <div className="panel-header"><div><h2 className="panel-title">Current Bill Desk</h2><p className="panel-desc">Configure customer, promo code, and payment mode</p></div>
                <button type="button" className="btn btn-ghost btn-sm" onClick={() => { setCart({}); setCoupon(''); setCustomerId(''); setWalkInName(''); setMessage({ text: '', type: '' }); }}>Clear</button>
              </div>
              <div className="drawer-body">
                <div className="form-group"><label htmlFor="customer-select">Customer Account (Khata Directory)</label><select id="customer-select" value={customerId} onChange={(event) => setCustomerId(event.target.value)}><option value="">-- Walk-in / Custom Name --</option>{customers.map((customer) => <option key={customer.id} value={customer.id}>{customer.name} · due {money(customer.balance)}</option>)}</select></div>
                {!customerId && <div className="form-group"><label htmlFor="customer-name">Customer Name</label><input id="customer-name" value={walkInName} onChange={(event) => setWalkInName(event.target.value)} placeholder="Walk-in Customer" /></div>}
                <div className="form-row">
                  <div className="form-group"><label htmlFor="payment-mode">Payment Mode</label><select id="payment-mode" value={paymentMode} onChange={(event) => setPaymentMode(event.target.value)}><option value="cash">Cash Counter</option><option value="upi">UPI / QR Scan</option><option value="khata">Khata (Customer Credit)</option></select></div>
                  <div className="form-group"><label htmlFor="order-status">Fulfillment Status</label><select id="order-status" value={orderStatus} onChange={(event) => setOrderStatus(event.target.value)}><option value="completed">Completed (Immediate)</option><option value="pending">Pending Dispatch</option></select></div>
                </div>
                <div className="form-group"><label htmlFor="coupon">Promo / Coupon Code</label><input id="coupon" value={coupon} onChange={(event) => setCoupon(event.target.value.toUpperCase())} placeholder="e.g. SAVE10, FLAT50" />
                  <div className="promo-chips">{[['SAVE10', '10% off above ₹500 (max ₹150)'], ['FLAT50', 'Flat ₹50 off above ₹300'], ['WELCOME', '5% off welcome promo'], ['WHOLESALE15', '15% off above ₹2000 (max ₹400)']].map(([code, description]) => <button type="button" className="promo-chip" key={code} title={description} onClick={() => setCoupon(code)}>{code}</button>)}</div>
                  <div className={`field-hint ${preview?.couponValid === false ? 'err' : preview?.couponValid ? 'ok' : ''}`}>{preview?.couponError || (coupon && preview?.couponValid ? `Promo applied: saved ${money(preview.totals.discount)}` : '')}</div>
                </div>
                <div className="cart-preview-box"><div className="cart-preview-title">Selected Line Items ({cartItems.length} SKUs, {cartItems.reduce((sum, item) => sum + item.qty, 0)} units)</div>
                  <div className={cartItems.length ? '' : 'cart-items-empty'}>{cartItems.length ? cartItems.map(({ product, qty }) => <div className="cart-mini-item" key={product.id}><span>{product.name} × {qty}</span><strong>{money(product.price * qty)}</strong></div>) : 'No items selected yet. Adjust quantities in the catalog table.'}</div>
                  <div className="cart-totals">
                    <CartTotal label="Gross Subtotal" value={preview?.totals?.subtotal} loading={previewLoading} />
                    <CartTotal label="Coupon Discount" value={preview?.totals?.discount} discount loading={previewLoading} />
                    <CartTotal label="GST (CGST + SGST)" value={preview?.totals?.tax} loading={previewLoading} />
                    <CartTotal label="Net Payable Total" value={preview?.totals?.total} grand loading={previewLoading} />
                  </div>
                </div>
                <button id="place" type="button" className="btn btn-primary btn-block" onClick={placeOrder} disabled={!cartItems.length || previewLoading || !preview?.totals}>Place Order &amp; Commit Stock</button>
              </div>
            </aside>
          </div>
        </section>}

        {tab === 'orders' && <section id="view-orders" className="tab-view"><div className="panel">
          <div className="panel-header"><div><h2 className="panel-title">Order History &amp; Dispatch Register</h2><p className="panel-desc">Sorted newest first. Click Invoice to open the printable GST tax invoice.</p></div><button className="btn btn-secondary btn-sm" onClick={() => loadOrders().catch((error) => flash(error.message, 'err'))}>Refresh</button></div>
          <div className="filter-bar">
            <div className="filter-item"><label htmlFor="orders-search">Search</label><input id="orders-search" value={ordersSearch} onChange={(event) => setOrdersSearch(event.target.value)} placeholder="Order #, customer, coupon..." /></div>
            <div className="filter-item"><label htmlFor="orders-status">Status</label><select id="orders-status" value={status} onChange={(event) => setStatus(event.target.value)}><option value="all">All Statuses</option><option value="completed">Completed</option><option value="pending">Pending</option><option value="cancelled">Cancelled</option></select></div>
            <div className="filter-item"><label htmlFor="orders-from">From Date</label><input id="orders-from" type="date" value={from} onChange={(event) => setFrom(event.target.value)} /></div>
            <div className="filter-item"><label htmlFor="orders-to">To Date</label><input id="orders-to" type="date" value={to} onChange={(event) => setTo(event.target.value)} /></div>
            <div className="filter-actions"><button className="btn btn-secondary" onClick={() => loadOrders().catch((error) => flash(error.message, 'err'))}>Apply Filter</button><button className="btn btn-ghost" onClick={() => { setOrdersSearch(''); setStatus('all'); setFrom(''); setTo(''); }}>Reset</button></div>
          </div>
          <div id="orders-action-msg" />
          <div className="table-wrap"><table id="orders" className="data-table"><thead><tr><th>Order #</th><th>Date</th><th>Customer</th><th>Items</th><th>Mode</th><th>Coupon</th><th className="r">Subtotal</th><th className="r">Discount</th><th className="r">GST</th><th className="r">Ledger Total</th><th>Status</th><th className="r">Actions</th></tr></thead><tbody>
            {orders.map((order) => <tr key={order.id}><td><strong>#{order.id}</strong></td><td>{order.date}</td><td><strong>{order.customer}</strong></td><td style={{ maxWidth: 260, fontSize: 12, color: '#475569' }}>{order.items.map((item) => `${item.name} (${item.qty})`).join(', ')}</td><td><span className="sku-code">{order.paymentMode.toUpperCase()}</span></td><td>{order.coupon ? <span className="gst-badge">{order.coupon}</span> : <span style={{ color: '#94a3b8' }}>-</span>}</td><td className="r">{money(order.subtotal)}</td><td className="r" style={{ color: '#15803d' }}>{order.discount ? `-${money(order.discount)}` : money(0)}</td><td className="r">{money(order.tax)}</td><td className="r"><strong>{money(order.total)}</strong></td><td><span className={`status-pill ${order.status}`}>{order.status}</span></td><td className="r" style={{ whiteSpace: 'nowrap' }}><a className="btn-link" href={`/api/orders/${order.id}/invoice`} target="_blank" rel="noreferrer">Invoice ↗</a>{order.status !== 'cancelled' && <button className="btn btn-danger-outline" onClick={() => cancelOrder(order.id)}>Cancel</button>}</td></tr>)}
            {!orders.length && <tr><td colSpan="12" className="c" style={{ padding: 24, color: '#64748b' }}>No orders match the selected criteria.</td></tr>}
          </tbody></table></div>
        </div></section>}

        {tab === 'khata' && <section id="view-khata" className="tab-view"><div className="khata-layout">
          <div className="panel"><div className="panel-header"><div><h2 className="panel-title">Customer Khata (Credit Accounts)</h2><p className="panel-desc">Track wholesale and retail credit limits, cumulative billing, and payment settlements.</p></div></div>
            <div className="table-wrap"><table id="customers-table" className="data-table"><thead><tr><th>Account</th><th>Type / GSTIN</th><th className="r">Credit Limit</th><th className="r">Opening Bal</th><th className="r">Total Billed</th><th className="r">Total Settled</th><th className="r">Balance Due</th><th className="r">Action</th></tr></thead><tbody>
              {customers.map((customer) => <tr key={customer.id}><td><strong>{customer.name}</strong><div className="prod-cat">{customer.phone}</div></td><td><span className="sku-code">{customer.type}</span>{customer.gstin && <div className="prod-cat">{customer.gstin}</div>}</td><td className="r">{money(customer.creditLimit)}</td><td className="r">{money(customer.openingBalance)}</td><td className="r">{money(customer.totalBilled)}</td><td className="r">{money(customer.totalSettled)}</td><td className="r"><strong style={{ color: customer.balance > 0 ? '#b91c1c' : '#15803d' }}>{money(customer.balance)}</strong></td><td className="r"><button type="button" className="btn btn-ghost btn-sm" onClick={() => setSettleId(String(customer.id))}>Settle</button></td></tr>)}
            </tbody></table></div>
          </div>
          <aside className="panel"><div className="panel-header"><div><h2 className="panel-title">Record Khata Settlement</h2><p className="panel-desc">Log a customer payment received via Cash, UPI, or NEFT</p></div></div>
            <form className="drawer-body" onSubmit={recordSettlement}><div className="form-group"><label htmlFor="settle-customer">Customer Account</label><select id="settle-customer" required value={settleId} onChange={(event) => setSettleId(event.target.value)}><option value="">Select account</option>{customers.map((customer) => <option key={customer.id} value={customer.id}>{customer.name}</option>)}</select></div>
              <div className="form-row"><div className="form-group"><label htmlFor="settle-amount">Amount Received (₹)</label><input id="settle-amount" required type="number" min="0.01" step="0.01" value={settleAmount} onChange={(event) => setSettleAmount(event.target.value)} placeholder="e.g. 500" /></div><div className="form-group"><label htmlFor="settle-mode">Payment Channel</label><select id="settle-mode" value={settleMode} onChange={(event) => setSettleMode(event.target.value)}><option value="upi">UPI / GPay</option><option value="cash">Cash</option><option value="neft">NEFT / Bank Transfer</option></select></div></div>
              <div className="form-group"><label htmlFor="settle-note">Reference / Note</label><input id="settle-note" value={settleNote} onChange={(event) => setSettleNote(event.target.value)} placeholder="e.g. Part payment against bills" /></div><button className="btn btn-primary btn-block">Record Payment Settlement</button>
              <hr className="divider" /><h3 className="sub-heading">Recent Settlement Receipts</h3><div className="settlements-feed">{settlements.length ? settlements.slice(0, 8).map((settlement) => <div className="settlement-card" key={settlement.id}><div className="settlement-card-top"><span>{settlement.customerName}</span><span style={{ color: '#15803d' }}>+{money(settlement.amount)}</span></div><div className="settlement-card-sub">{settlement.date} · {settlement.mode.toUpperCase()} · {settlement.note}</div></div>) : <div className="prod-cat">No settlements logged yet.</div>}</div>
            </form>
          </aside>
        </div></section>}

        {tab === 'audit' && <section id="view-audit" className="tab-view">
          <div className="panel" style={{ marginBottom: 20 }}><div className="panel-header"><div><h2 className="panel-title">Accountant Invoice vs. Order Ledger Reconciliation</h2><p className="panel-desc">Compares stored order totals with printable invoice totals.</p></div><div className={`status-pill ${reconciliationOk ? 'completed' : 'cancelled'}`}>{reconciliation ? reconciliationOk ? `All ${reconciliation.totalChecked} Active Invoices Balanced` : `${reconciliation.mismatchCount} Mismatches` : 'Checking…'}</div></div>
            <div className="table-wrap"><table id="recon-table" className="data-table"><thead><tr><th>Order #</th><th>Date</th><th>Customer</th><th className="r">Ledger GST</th><th className="r">Invoice GST</th><th className="r">Ledger Total</th><th className="r">Invoice Total</th><th className="r">Variance</th><th>Audit Status</th></tr></thead><tbody>
              {(reconciliation?.rows || []).map((row) => { const delta = Number(row.ledgerTotal) - Number(row.invoiceTotal); return <tr key={row.orderId}><td><a className="btn-link" href={`/api/orders/${row.orderId}/invoice`} target="_blank" rel="noreferrer">#{row.orderId} ↗</a></td><td>{row.date}</td><td>{row.customer}</td><td className="r">{money(row.ledgerTax)}</td><td className="r">{money(row.invoiceTax)}</td><td className="r"><strong>{money(row.ledgerTotal)}</strong></td><td className="r"><strong>{money(row.invoiceTotal)}</strong></td><td className="r" style={{ color: row.matched ? '#15803d' : '#b91c1c' }}>{delta > 0 ? '+' : ''}{money(delta)}</td><td><span className={`status-pill ${row.matched ? 'completed' : 'cancelled'}`}>{row.matched ? 'Matched' : 'Mismatch'}</span></td></tr>; })}
              {!reconciliation?.rows?.length && <tr><td colSpan="9" className="c" style={{ padding: 24, color: '#64748b' }}>No orders available for reconciliation.</td></tr>}
            </tbody></table></div>
          </div>
          <div className="panel"><div className="panel-header"><div><h2 className="panel-title">Warehouse Stock &amp; Wholesale Reservation Matrix</h2><p className="panel-desc">Physical stock versus reserved units and net sellable units.</p></div></div>
            <div className="table-wrap"><table id="inventory-audit-table" className="data-table"><thead><tr><th>SKU</th><th>Product Name</th><th>Category</th><th>HSN</th><th className="r">GST Slab</th><th className="r">Unit Price</th><th className="r">Physical Stock</th><th className="r">Reserved Hold</th><th className="r">Net Sellable</th><th>Stock Health</th></tr></thead><tbody>
              {products.map((product) => { const health = product.sellable === 0 ? ['out', 'Depleted'] : product.sellable <= 2 ? ['low', 'Critical (1–2 Left)'] : product.sellable <= product.reorderLevel ? ['low', `Below Reorder (${product.reorderLevel})`] : ['in', 'Healthy']; return <tr key={product.id}><td><span className="sku-code">{product.sku}</span></td><td><strong>{product.name}</strong></td><td>{product.category}</td><td><span className="hsn-badge">{product.hsn}</span></td><td className="r">{product.gstPercent}%</td><td className="r">{money(product.price)}</td><td className="r">{product.stock}</td><td className="r">{product.reserved}</td><td className="r"><strong>{product.sellable}</strong></td><td><span className={`stock-pill ${health[0]}`}>{health[1]}</span></td></tr>; })}
            </tbody></table></div>
          </div>
        </section>}

        {tab === 'stock' && <section id="view-stock" className="tab-view">
          <div className="panel" style={{ marginBottom: 20 }}><div className="panel-header"><div><h2 className="panel-title">Receive New Stock</h2><p className="panel-desc">Record supplier stock by quantity and purchase cost. Sales automatically reduce stock and retain the cost used for profit reporting.</p></div></div>
            <div className="table-wrap"><table className="data-table"><thead><tr><th>Product</th><th className="r">Current Stock</th><th className="r">Average Unit Cost</th><th>Receive Quantity</th><th>Purchase Cost / Unit (₹)</th><th>Existing Stock Cost / Unit (₹)</th><th></th></tr></thead><tbody>
              {products.map((product) => { const values = restockForms[product.id] || {}; const setValue = (key, value) => setRestockForms((current) => ({ ...current, [product.id]: { ...current[product.id], [key]: value } })); return <tr key={product.id}><td><span className="sku-code">{product.sku}</span><div><strong>{product.name}</strong></div></td><td className="r">{product.stock}</td><td className="r">{product.averageCost == null ? 'Not recorded' : money(product.averageCost)}</td>
                <td><input aria-label={`Receive quantity for ${product.name}`} type="number" min="1" step="1" value={values.quantity || ''} onChange={(event) => setValue('quantity', event.target.value)} /></td>
                <td><input aria-label={`Purchase cost per unit for ${product.name}`} type="number" min="0" step="0.01" value={values.unitCost || ''} onChange={(event) => setValue('unitCost', event.target.value)} /></td>
                <td>{product.averageCost == null && product.stock > 0 ? <input aria-label={`Existing stock cost per unit for ${product.name}`} type="number" min="0" step="0.01" value={values.openingUnitCost || ''} onChange={(event) => setValue('openingUnitCost', event.target.value)} /> : <span className="prod-cat">{product.averageCost == null ? 'No existing units' : 'Already costed'}</span>}</td>
                <td><button className="btn btn-primary btn-sm" disabled={!values.quantity || values.unitCost == null || values.unitCost === ''} onClick={(event) => receiveStock(event, product)}>Receive</button></td></tr>; })}
            </tbody></table></div>
          </div>
          <div className="panel" style={{ marginBottom: 20 }}><div className="panel-header"><div><h2 className="panel-title">Daily Stock Movement</h2><p className="panel-desc">Receipts, billed quantities, and stock restored after cancellations.</p></div><input aria-label="Stock movement date" type="date" value={stockDay} onChange={(event) => setStockDay(event.target.value)} /></div>
            <div className="table-wrap"><table className="data-table"><thead><tr><th>Time</th><th>SKU / Product</th><th>Movement</th><th className="r">Units</th><th className="r">Stock After</th><th className="r">Unit Cost</th><th>Order</th></tr></thead><tbody>
              {stockMovements.map((row) => <tr key={row.id}><td>{new Date(row.date).toLocaleTimeString()}</td><td><span className="sku-code">{row.sku}</span><div>{row.product}</div></td><td>{row.type.replace('_', ' ')}</td><td className="r">{row.type === 'SALE' ? `-${row.quantity}` : `+${row.quantity}`}</td><td className="r">{row.stockAfter}</td><td className="r">{row.unitCost == null ? 'Unknown' : money(row.unitCost)}</td><td>{row.orderId ? `#${row.orderId}` : '—'}</td></tr>)}
              {!stockMovements.length && <tr><td colSpan="7" className="c" style={{ padding: 24, color: '#64748b' }}>No stock movements recorded for this date.</td></tr>}
            </tbody></table></div>
          </div>
          <div className="panel"><div className="panel-header"><div><h2 className="panel-title">Product Sales &amp; Gross Profit</h2><p className="panel-desc">Sales exclude GST and include discounts; cost uses average purchase cost captured when each order was placed. Cancelled orders are excluded.</p></div><div className="filter-item"><label htmlFor="profit-from">From</label><input id="profit-from" type="date" value={profitFrom} onChange={(event) => setProfitFrom(event.target.value)} /></div><div className="filter-item"><label htmlFor="profit-to">To</label><input id="profit-to" type="date" value={profitTo} onChange={(event) => setProfitTo(event.target.value)} /></div></div>
            <div className="table-wrap"><table className="data-table"><thead><tr><th>SKU / Product</th><th className="r">Units Sold</th><th className="r">Sales Before GST</th><th className="r">Cost of Goods</th><th className="r">Gross Profit</th></tr></thead><tbody>
              {profitRows.map((row) => <tr key={row.productId}><td><span className="sku-code">{row.sku}</span><div>{row.product}</div></td><td className="r">{row.unitsSold}</td><td className="r">{money(row.salesBeforeTax)}</td><td className="r">{row.costOfGoods == null ? `Missing cost for ${row.unitsWithoutCost} unit(s)` : money(row.costOfGoods)}</td><td className="r"><strong>{row.grossProfit == null ? 'Unavailable' : money(row.grossProfit)}</strong></td></tr>)}
              {!profitRows.length && <tr><td colSpan="5" className="c" style={{ padding: 24, color: '#64748b' }}>No sales recorded yet.</td></tr>}
            </tbody></table></div>
          </div>
        </section>}
      </main>
    </>
  );
}

function OwnerLogin({ ownerRegistered, onAuthenticated }) {
  const [name, setName] = useState('');
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [error, setError] = useState('');
  const [busy, setBusy] = useState(false);

  async function submit(event) {
    event.preventDefault();
    setError('');
    setBusy(true);
    try {
      const path = ownerRegistered ? '/api/auth/login' : '/api/auth/register';
      const body = ownerRegistered ? { email, password } : { name, email, password };
      const currentOwner = await request(path, { method: 'POST', body: JSON.stringify(body) });
      onAuthenticated(currentOwner);
    } catch (requestError) {
      setError(requestError.message);
    } finally {
      setBusy(false);
    }
  }

  return (
    <main className="auth-screen">
      <section className="auth-card">
        <div className="auth-brand"><div className="brand-logo">SL</div><div><h1>ShopLedger</h1><p>Owner access · Whitefield, Bengaluru</p></div></div>
        <div className="auth-heading"><span className="auth-eyebrow">SHOP OWNER</span><h2>{ownerRegistered ? 'Welcome back' : 'Set up owner account'}</h2><p>{ownerRegistered ? 'Sign in with the email registered for this shop.' : 'Create the first owner account to secure this shop workspace.'}</p></div>
        <form onSubmit={submit} className="auth-form">
          {!ownerRegistered && <div className="form-group"><label htmlFor="owner-name">Owner name</label><input id="owner-name" autoComplete="name" required maxLength="120" value={name} onChange={(event) => setName(event.target.value)} placeholder="Your name" /></div>}
          <div className="form-group"><label htmlFor="owner-email">Email address</label><input id="owner-email" type="email" autoComplete="username" required maxLength="254" value={email} onChange={(event) => setEmail(event.target.value)} placeholder="owner@example.com" /></div>
          <div className="form-group"><label htmlFor="owner-password">Password</label><input id="owner-password" type="password" autoComplete={ownerRegistered ? 'current-password' : 'new-password'} required minLength={ownerRegistered ? undefined : 8} maxLength="100" value={password} onChange={(event) => setPassword(event.target.value)} placeholder={ownerRegistered ? 'Enter your password' : 'At least 8 characters'} /></div>
          {error && <div className="auth-error" role="alert">{error}</div>}
          <button className="btn btn-primary btn-block auth-submit" disabled={busy}>{busy ? 'Please wait…' : ownerRegistered ? 'Sign in to ShopLedger' : 'Create owner account'}</button>
        </form>
        <p className="auth-footnote">This workspace is for the shop owner. Customer Khata accounts are managed inside ShopLedger and do not sign in here.</p>
      </section>
    </main>
  );
}

function Kpi({ label, value, foot }) {
  return <div className="kpi-card"><div className="kpi-label">{label}</div><div className="kpi-value">{value}</div><div className="kpi-foot">{foot}</div></div>;
}

function ProductRow({ product, qty, onQty }) {
  const stockClass = product.sellable === 0 ? 'out' : product.sellable <= 2 ? 'low' : 'in';
  const stockText = product.sellable === 0 ? 'Out of Stock (0)' : product.sellable <= 2 ? `${product.sellable} Left (Low)` : `${product.sellable} Available`;
  return <tr><td><div><span className="sku-code">{product.sku}</span><span className="prod-name">{product.name}</span></div><div className="prod-cat">{product.category} · per {product.unit || 'unit'}</div></td>
    <td><span className="hsn-badge">HSN {product.hsn}</span><span className="gst-badge">{product.gstPercent}% GST</span></td><td className="r"><strong>{money(product.price)}</strong></td>
    <td className="r"><span className={`stock-pill ${stockClass}`}>{stockText}</span>{product.reserved > 0 && <div className="prod-cat">Physical: {product.stock} · Reserved: {product.reserved}</div>}</td>
    <td className="c"><div className="qty-stepper"><button type="button" className="qty-btn" aria-label={`Decrease ${product.name}`} onClick={() => onQty(product, qty - 1)}>−</button><input type="number" min="0" max={product.sellable} value={qty} aria-label={`Quantity for ${product.name}`} onChange={(event) => onQty(product, event.target.value)} /><button type="button" className="qty-btn" aria-label={`Increase ${product.name}`} disabled={qty >= product.sellable} onClick={() => onQty(product, qty + 1)}>+</button></div></td>
  </tr>;
}

function CartTotal({ label, value, discount = false, grand = false, loading = false }) {
  const shown = loading ? 'Calculating…' : discount ? `-${money(value)}` : money(value);
  return <div className={`cart-row ${discount ? 'discount-row' : ''} ${grand ? 'grand-row' : ''}`}><span>{label}</span><strong>{shown}</strong></div>;
}
