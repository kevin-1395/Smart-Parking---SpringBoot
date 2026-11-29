MERGE INTO parking_spots (spot_number, spot_type, occupied)
KEY (spot_number)
VALUES
('M-01', 'MOTORCYCLE', FALSE),
('M-02', 'MOTORCYCLE', FALSE),
('M-03', 'MOTORCYCLE', FALSE),
('C-01', 'COMPACT', FALSE),
('C-02', 'COMPACT', FALSE),
('C-03', 'COMPACT', FALSE),
('L-01', 'LARGE', FALSE),
('L-02', 'LARGE', FALSE);