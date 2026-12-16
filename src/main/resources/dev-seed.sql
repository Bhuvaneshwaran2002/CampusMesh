INSERT INTO resources(title,owner_name,category,capacity,location,opens,closes)
SELECT title,'Academic Services','Laboratory',seats,'Science block','08:00'::time,'18:00'::time
FROM (VALUES ('Computing Lab A',30),('Computing Lab B',40)) labs(title,seats)
WHERE NOT EXISTS (SELECT FROM resources r WHERE r.title=labs.title)@@
