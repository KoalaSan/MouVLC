import unittest,datetime,zipfile,io
from horarios import active,seconds,norm
class Test(unittest.TestCase):
 def test_dia(self):
  self.assertEqual(seconds('25:10:00'),90600)
 def test_tildes(self):
  self.assertEqual(norm('XÀTIVA'),'xativa')
 def test_excepcion(self):
  with zipfile.ZipFile(io.BytesIO(),'w') as z:
   z.writestr('calendar.txt','service_id,wednesday,start_date,end_date\na,1,20261201,20261231\n')
   z.writestr('calendar_dates.txt','service_id,date,exception_type\na,20261223,2\nb,20261223,1\n')
   self.assertEqual(active(z,datetime.date(2026,12,23)),{'b'})
