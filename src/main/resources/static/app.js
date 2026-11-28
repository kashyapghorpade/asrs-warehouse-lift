
const $ = id => document.getElementById(id);

async function api(path, options = {}) {
    const response = await fetch('/api' + path, {
        headers: { 'Content-Type': 'application/json' },
        ...options
    });

    const data = await response.json().catch(() => ({}));

    if (!response.ok) {
        throw new Error(data.error || `API request failed: ${response.status}`);
    }

    return data;
}

function toast(message) {
    const element = $('toast');

    if (element) {
        element.textContent = message;
        element.classList.add('show');

        setTimeout(() => {
            element.classList.remove('show');
        }, 3000);
    } else {
        console.log(message);
    }
}

function esc(value) {
    return String(value ?? '').replace(/[&<>"']/g, character => ({
        '&': '&amp;',
        '<': '&lt;',
        '>': '&gt;',
        '"': '&quot;',
        "'": '&#39;'
    })[character]);
}

function setText(id, value) {
    const element = $(id);
    if (element) element.textContent = value;
}

function drawTiers(requested = [], visited = []) {
    const tiersElement = $('tiers');

    if (!tiersElement) return;

    tiersElement.innerHTML = Array.from({ length: 20 }, (_, index) => 20 - index)
            .map(floor => `
            <div class="tier ${visited.includes(floor) ? 'request' : ''}">
                <span>FLOOR ${floor}</span>
                <span>
                    ${visited.includes(floor)
                ? 'VISITED'
                : requested.includes(floor) ? 'REQUEST' : ''}
                </span>
            </div>
        `).join('') +
        '<div class="tier depot"><b>FLOOR 0 · PACKING / DISPATCH</b></div>';
}

function move(floor) {
    setText('liftPosition', 'Lift at Floor ' + floor);

    const liftCar = $('liftCar');

    if (liftCar) {
        liftCar.style.bottom = (8 + floor * 5) + 'px';
    }
}

async function animate(route, tiers) {
    const visited = [];

    drawTiers(tiers, visited);

    for (const floor of route) {
        move(floor);

        if (floor > 0) {
            visited.push(floor);
        }

        drawTiers(tiers, visited);

        await new Promise(resolve => setTimeout(resolve, 350));
    }

    move(0);
}

/* Populate the product dropdown using the products API */
function populateProducts(products, inventory) {
    const dropdown = $('productId');

    if (!dropdown) {
        console.error('Product dropdown not found. Check the productId in index.html.');
        return;
    }

    if (!Array.isArray(products) || products.length === 0) {
        dropdown.innerHTML = '<option value="">No products available</option>';
        return;
    }

    const stockByProduct = {};

    if (Array.isArray(inventory)) {
        inventory.forEach(item => {
            const productId = item.product_id;
            const quantity = Number(item.quantity || 0);

            stockByProduct[productId] =
                (stockByProduct[productId] || 0) + quantity;
        });
    }

    dropdown.innerHTML =
        '<option value="">Select a product</option>' +
        products.map(product => {
            const stock = stockByProduct[product.product_id] ?? 0;

            return `
                <option value="${product.product_id}">
                    ${esc(product.product_name)}
                    (Stock: ${stock})
                </option>
            `;
        }).join('');

    console.log('Products loaded:', products);
}

/* Load dashboard information */
async function load() {
    try {
        setText('apiStatus', 'Connecting...');

        const [analytics, orders, inventory, trips, products] =
            await Promise.all([
                api('/analytics'),
                api('/orders'),
                api('/inventory'),
                api('/lift/trips'),
                api('/products')
            ]);

        setText('apiStatus', 'API connected');

        // Dashboard cards
        setText('totalOrders', analytics.totalOrders ?? 0);
        setText('fulfilledOrders', analytics.fulfilledOrders ?? 0);
        setText('pendingOrders', analytics.pendingOrders ?? 0);
        setText('trips', analytics.trips ?? 0);
        setText('movement', analytics.totalMovement ?? 0);
        setText(
            'utilization',
            (analytics.weightUtilizationPercent ?? 0) + '%'
        );

        // Product dropdown
        populateProducts(products, inventory);

        // Inventory table
        const inventoryBody = $('inventoryBody');

        if (inventoryBody) {
            inventoryBody.innerHTML = inventory.map(item => `
                <tr>
                    <td>${esc(item.product_name)}</td>
                    <td>${esc(item.sku)}</td>
                    <td>${esc(item.floor)}</td>
                    <td>${esc(item.bin_code)}</td>
                    <td>${esc(item.unit_weight_kg)} kg</td>
                    <td>${esc(item.quantity)}</td>
                </tr>
            `).join('');
        }

        // Orders table
        const ordersBody = $('ordersBody');

        if (ordersBody) {
            ordersBody.innerHTML = orders.map(order => `
                <tr>
                    <td>${esc(order.order_number)}</td>
                    <td>${esc(order.customer_name)}</td>
                    <td>${esc(order.status)}</td>
                    <td>${esc(order.picked_units)}/${esc(order.requested_units)}</td>
                </tr>
            `).join('');
        }

        // Lift trips table
        const tripsBody = $('tripsBody');

        if (tripsBody) {
            tripsBody.innerHTML = trips.slice(0, 10).map(trip => `
                <tr>
                    <td>${esc(trip.trip_id)}</td>
                    <td>${esc(trip.algorithm)}</td>
                    <td>${esc(trip.movement_sequence)}</td>
                    <td>${esc(trip.total_movement)}</td>
                    <td>${esc(trip.total_units)}</td>
                    <td>${esc(trip.total_weight_kg)} kg</td>
                </tr>
            `).join('');
        }

    } catch (error) {
        console.error('Dashboard loading error:', error);
        setText('apiStatus', 'API unavailable');
        toast(error.message);
    }
}

/* Create a new order */
const orderForm = $('orderForm');

if (orderForm) {
    orderForm.addEventListener('submit', async event => {
        event.preventDefault();

        try {
            const customerId = Number($('customerId')?.value);
            const productId = Number($('productId')?.value);
            const quantity = Number($('quantity')?.value);

            if (!productId) {
                toast('Please select a product.');
                return;
            }

            if (!quantity || quantity < 1) {
                toast('Please enter a valid quantity.');
                return;
            }

            const result = await api('/orders', {
                method: 'POST',
                body: JSON.stringify({
                    customerId,
                    items: [{
                        productId,
                        quantity
                    }]
                })
            });

            toast('Created ' + result.orderNumber);

            await load();

        } catch (error) {
            console.error('Order creation error:', error);
            toast(error.message);
        }
    });
}

/* Run the C-LOOK lift simulation */
async function processOrders() {
    try {
        const selectedAlgorithm = $('algorithm')?.value || 'C-LOOK';

        const result = await api(
            '/lift/process?algorithm=' + encodeURIComponent(selectedAlgorithm),
            {
            method: 'POST'
        });

        if (!result.tripCount) {
            toast('No pickable pending requests. Check stock.');
            await load();
            return;
        }

        for (const trip of result.trips) {
            setText('route', trip.route.join(' → '));

            setText(
                'routeSummary',
                `Trip ${trip.tripId}: ${trip.units} units, ` +
                `${trip.weightKg} kg, ${trip.movement} floor units`
            );

            await animate(trip.route, trip.tiersVisited);
        }

        toast('Completed ' + result.tripCount + ' trip(s)');

        await load();

    } catch (error) {
        console.error('Lift simulation error:', error);
        toast(error.message);
    }

}

/* Make function available to the dashboard button */
window.processOrders = processOrders;

/* Initial dashboard setup */
drawTiers();
load();