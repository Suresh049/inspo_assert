import { Observable, BehaviorSubject } from 'rxjs';
import { AuthService } from 'src/app/services/auth.service';
import { Injectable, NgZone, OnDestroy } from '@angular/core';
import * as SockJS from 'sockjs-client';
import { Client, StompSubscription, Message } from '@stomp/stompjs';
import { filter, switchMap } from 'rxjs/operators';

export enum SocketClientState {
  ATTEMPTING,
  CONNECTED
}

@Injectable({
  providedIn: 'root'
})
export class WebsocketService implements OnDestroy {

  private stompClient!: Client;
  private state: BehaviorSubject<SocketClientState> =
    new BehaviorSubject<SocketClientState>(SocketClientState.ATTEMPTING);

  constructor(private auth: AuthService, private ngZone: NgZone) { }

  connect(): void {
    if (this.stompClient?.active) {
      return; // Already connected or connecting, skip
    }

    const serverUrl = this.auth.HOST_URL + 'socket';

    // ✅ v6+ API: configure Client with webSocketFactory instead of Stomp.over()
    this.stompClient = new Client({
      webSocketFactory: () => new SockJS(serverUrl) as any,

      // ✅ Called when STOMP connection is established
      onConnect: () => {
        this.state.next(SocketClientState.CONNECTED);
      },

      // ✅ Called on STOMP-level error
      onStompError: (frame) => {
        console.error('STOMP error:', frame);
        this.state.next(SocketClientState.ATTEMPTING);
      },

      // ✅ Called when WebSocket closes unexpectedly
      onDisconnect: () => {
        this.state.next(SocketClientState.ATTEMPTING);
      },

      // Auto-reconnect every 5 seconds on drop
      reconnectDelay: 5000,
    });

    // ✅ v6+ uses activate() not connect()
    this.stompClient.activate();
  }

  onMessage(
    topic: string,
    handler: (msg: Message) => any = WebsocketService.jsonHandler
  ): Observable<any> {
    return this.waitForConnection().pipe(
      switchMap(client => {
        return new Observable<any>(observer => {
          const subscription: StompSubscription = client.subscribe(topic, message => {
            this.ngZone.run(() => {
              observer.next(handler(message));
            });
          });
          // Cleanup: unsubscribe from topic when observable is unsubscribed
          return () => client.unsubscribe(subscription.id);
        });
      })
    );
  }

  private waitForConnection(): Observable<Client> {
    return new Observable<Client>(observer => {
      const stateSub = this.state
        .pipe(filter(state => state === SocketClientState.CONNECTED))
        .subscribe(() => {
          observer.next(this.stompClient);
        });
      return () => stateSub.unsubscribe();
    });
  }

  ngOnDestroy(): void {
    if (this.stompClient?.active) {
      // ✅ v6+ uses deactivate() not disconnect()
      this.stompClient.deactivate();
      this.state.next(SocketClientState.ATTEMPTING);
    }
  }

  static jsonHandler(message: Message): any {
    return JSON.parse(message.body);
  }

  static textHandler(message: Message): string {
    return message.body;
  }
}
