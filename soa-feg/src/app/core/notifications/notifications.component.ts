import {Component, NgZone, OnDestroy, OnInit} from '@angular/core';
import {API_BASE_URL, AUTH_CHANGED_EVENT, AuthStore} from 'utils';

interface Toast {
  id: number;
  title: string;
  message: string;
}

/**
 * Receives server-side notifications (Server-Sent Events) from notification-service through the gateway.
 * EventSource can't send headers, so the JWT is passed as the access_token query parameter.
 */
@Component({
  selector: 'pmo-notifications',
  template: `
    <div class="fixed bottom-4 right-4 z-50 space-y-2 w-80">
      <div *ngFor="let toast of toasts" (click)="dismiss(toast.id)"
           class="bg-gray-800 text-white rounded-lg shadow-lg p-4 cursor-pointer">
        <p class="font-semibold">{{ toast.title }}</p>
        <p class="text-sm text-gray-200">{{ toast.message }}</p>
      </div>
    </div>
  `
})
export class NotificationsComponent implements OnInit, OnDestroy {
  toasts: Toast[] = [];

  private source: EventSource | null = null;
  private reconnectTimer: any = null;
  private nextId = 0;
  private readonly onAuthChanged = () => this.connect();

  constructor(private zone: NgZone) {
  }

  ngOnInit(): void {
    window.addEventListener(AUTH_CHANGED_EVENT, this.onAuthChanged);
    this.connect();
  }

  ngOnDestroy(): void {
    window.removeEventListener(AUTH_CHANGED_EVENT, this.onAuthChanged);
    this.disconnect();
  }

  dismiss(id: number): void {
    this.toasts = this.toasts.filter(t => t.id !== id);
  }

  private connect(): void {
    this.disconnect();
    const token = AuthStore.token();
    if (!token) {
      return;
    }

    const source = new EventSource(`${API_BASE_URL}/notifications/stream?access_token=${encodeURIComponent(token)}`);
    source.addEventListener('ORDER_PLACED', (event: MessageEvent) => {
      this.zone.run(() => this.onOrderPlaced(JSON.parse(event.data)));
    });
    source.onerror = () => {
      // the browser retries on network errors by itself, but gives up after an HTTP error (e.g. 502 while
      // the backend restarts), so retry manually as long as the user is still logged in
      if (source.readyState === EventSource.CLOSED && AuthStore.isLoggedIn()) {
        this.reconnectTimer = setTimeout(() => this.connect(), 5000);
      }
    };
    this.source = source;
  }

  private disconnect(): void {
    clearTimeout(this.reconnectTimer);
    this.source?.close();
    this.source = null;
  }

  private onOrderPlaced(order: any): void {
    const isOwn = order.username === AuthStore.session()?.username;
    this.show(
      isOwn ? 'Your order was placed' : `New order from ${order.username}`,
      `${order.items?.length ?? 0} item(s), total ${order.total}. A confirmation email is on its way to ${order.emailAddress}.`
    );
  }

  private show(title: string, message: string): void {
    const id = this.nextId++;
    this.toasts = [...this.toasts, {id, title, message}];
    setTimeout(() => this.zone.run(() => this.dismiss(id)), 8000);
  }
}
