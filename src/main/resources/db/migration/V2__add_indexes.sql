-- V2: indexes for the queries the app runs most often

-- "My bookings" looks up bookings by user
CREATE INDEX IF NOT EXISTS idx_bookings_user ON bookings (user_id);

-- The expiry job looks for PENDING_PAYMENT bookings past their deadline, every 30 seconds
CREATE INDEX IF NOT EXISTS idx_bookings_status_expires ON bookings (status, expires_at);

-- Tickets are looked up by booking (cancel) and listed per user via booking
CREATE INDEX IF NOT EXISTS idx_tickets_booking ON tickets (booking_id);