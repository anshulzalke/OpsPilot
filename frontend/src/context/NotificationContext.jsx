import { createContext, useCallback, useContext, useEffect, useRef, useState } from 'react';
import { Client } from '@stomp/stompjs';
import { useAuth } from './AuthContext';
import { useToast } from './ToastContext';
import { notificationService } from '../services/notificationService';

const NotificationContext = createContext(null);

function resolveWsUrl() {
  if (import.meta.env.VITE_WS_URL) {
    return import.meta.env.VITE_WS_URL;
  }
  const protocol = window.location.protocol === 'https:' ? 'wss:' : 'ws:';
  return `${protocol}//${window.location.host}/ws`;
}

export function NotificationProvider({ children }) {
  const { isAuthenticated, accessToken } = useAuth();
  const { showToast } = useToast();
  const [notifications, setNotifications] = useState([]);
  const [unreadCount, setUnreadCount] = useState(0);
  const clientRef = useRef(null);

  const refreshFeed = useCallback(async () => {
    if (!isAuthenticated) return;
    try {
      const [pageData, count] = await Promise.all([
        notificationService.list({ page: 0, size: 15 }),
        notificationService.unreadCount(),
      ]);
      setNotifications(pageData?.content || []);
      setUnreadCount(count);
    } catch {
      // Keep current state if transient poll fails
    }
  }, [isAuthenticated]);

  useEffect(() => {
    if (!isAuthenticated || !accessToken) {
      setNotifications([]);
      setUnreadCount(0);
      if (clientRef.current) {
        clientRef.current.deactivate();
        clientRef.current = null;
      }
      return undefined;
    }

    refreshFeed();

    const stompClient = new Client({
      brokerURL: resolveWsUrl(),
      connectHeaders: {
        Authorization: `Bearer ${accessToken}`,
      },
      reconnectDelay: 5000,
      onConnect: () => {
        stompClient.subscribe('/user/queue/notifications', (frame) => {
          try {
            const incoming = JSON.parse(frame.body);
            setNotifications((prev) => [incoming, ...prev].slice(0, 30));
            setUnreadCount((c) => c + 1);
            showToast({
              type: incoming.type?.includes('BREACHED') || incoming.type?.includes('ESCALATED') ? 'warning' : 'info',
              title: incoming.title,
              message: incoming.message,
            });
          } catch {
            // ignore malformed frames
          }
        });
      },
    });

    stompClient.activate();
    clientRef.current = stompClient;

    return () => {
      stompClient.deactivate();
      clientRef.current = null;
    };
  }, [isAuthenticated, accessToken, refreshFeed, showToast]);

  const markAsRead = useCallback(async (id) => {
    await notificationService.markAsRead(id);
    setNotifications((prev) =>
      prev.map((n) => (n.id === id ? { ...n, read: true } : n))
    );
    setUnreadCount((c) => Math.max(0, c - 1));
  }, []);

  const markAllAsRead = useCallback(async () => {
    await notificationService.markAllAsRead();
    setNotifications((prev) => prev.map((n) => ({ ...n, read: true })));
    setUnreadCount(0);
  }, []);

  return (
    <NotificationContext.Provider
      value={{ notifications, unreadCount, refreshFeed, markAsRead, markAllAsRead }}
    >
      {children}
    </NotificationContext.Provider>
  );
}

export function useNotifications() {
  const ctx = useContext(NotificationContext);
  if (!ctx) {
    throw new Error('useNotifications must be used within NotificationProvider');
  }
  return ctx;
}
