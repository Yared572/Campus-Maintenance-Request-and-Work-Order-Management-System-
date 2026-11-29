-- Recommended production indexes (verify with your DB administrator before applying)
CREATE INDEX idx_requests_status_created ON maintenance_requests(status, created_at);
CREATE INDEX idx_requests_requester ON maintenance_requests(requester_id);
CREATE INDEX idx_requests_technician ON maintenance_requests(technician_id);
CREATE INDEX idx_history_request_created ON request_history(request_id, created_at);
CREATE INDEX idx_notifications_recipient_created ON notifications(recipient_id, created_at);
