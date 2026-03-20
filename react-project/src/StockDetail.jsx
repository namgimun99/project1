import { useEffect, useState } from 'react';
import { useParams, Link } from 'react-router-dom';
import axios from 'axios';

const API_BASE = 'http://localhost:8080/api/stock';

function StockDetail() {
  const { stockCode } = useParams();
  const [stockData, setStockData] = useState([]);
  const [loading, setLoading] = useState(false);

  // Default: last 30 days
  const today = new Date().toISOString().split('T')[0];
  const thirtyDaysAgo = new Date(Date.now() - 30 * 86400000).toISOString().split('T')[0];
  const [from, setFrom] = useState(thirtyDaysAgo);
  const [to, setTo] = useState(today);

  useEffect(() => {
    loadStockData();
  }, [stockCode, from, to]);

  const loadStockData = async () => {
    setLoading(true);
    try {
      const res = await axios.get(`${API_BASE}/daily/${stockCode}?from=${from}&to=${to}`, {
        withCredentials: true,
      });
      setStockData(res.data || []);
    } catch (err) {
      console.error('종목 데이터 로딩 실패', err);
    }
    setLoading(false);
  };

  const formatNumber = (num) => {
    if (num == null) return '-';
    return num.toLocaleString();
  };

  // Get stock name from first data entry
  const stockName = stockData.length > 0 ? stockData[0].stockName : stockCode;

  return (
    <div style={{ padding: '20px', maxWidth: '1000px', margin: '0 auto' }}>
      <div style={{ display: 'flex', alignItems: 'center', gap: '15px', marginBottom: '20px' }}>
        <Link to="/stock" style={{ textDecoration: 'none', fontSize: '18px' }}>← 대시보드</Link>
        <h2 style={{ margin: 0 }}>{stockName} ({stockCode})</h2>
      </div>

      <div style={{ display: 'flex', gap: '10px', marginBottom: '20px', alignItems: 'center' }}>
        <label>기간:</label>
        <input type="date" value={from} onChange={(e) => setFrom(e.target.value)} style={{ padding: '6px' }} />
        <span>~</span>
        <input type="date" value={to} onChange={(e) => setTo(e.target.value)} style={{ padding: '6px' }} />
        <button onClick={loadStockData} style={btnStyle}>조회</button>
      </div>

      {loading && <p>로딩 중...</p>}

      {stockData.length === 0 ? (
        <p style={{ color: '#999' }}>해당 기간에 수집된 데이터가 없습니다.</p>
      ) : (
        <div style={{ overflowX: 'auto' }}>
          <table style={tableStyle}>
            <thead>
              <tr style={{ backgroundColor: '#f5f5f5' }}>
                <th style={thStyle}>날짜</th>
                <th style={thStyle}>수집시간</th>
                <th style={thStyle}>시가</th>
                <th style={thStyle}>종가</th>
                <th style={thStyle}>고가</th>
                <th style={thStyle}>저가</th>
                <th style={thStyle}>거래량</th>
                <th style={thStyle}>등락률</th>
              </tr>
            </thead>
            <tbody>
              {stockData.map((stock, idx) => (
                <tr key={idx}>
                  <td style={tdStyle}>{stock.tradeDate}</td>
                  <td style={tdStyle}>{stock.collectionTime === 'MORNING_9AM' ? '오전' : '오후'}</td>
                  <td style={tdStyle}>{formatNumber(stock.openPrice)}</td>
                  <td style={tdStyle}>{formatNumber(stock.closePrice)}</td>
                  <td style={tdStyle}>{formatNumber(stock.highPrice)}</td>
                  <td style={tdStyle}>{formatNumber(stock.lowPrice)}</td>
                  <td style={tdStyle}>{formatNumber(stock.volume)}</td>
                  <td style={{ ...tdStyle, color: stock.changeRate > 0 ? 'red' : stock.changeRate < 0 ? 'blue' : 'black' }}>
                    {stock.changeRate != null ? `${stock.changeRate > 0 ? '+' : ''}${stock.changeRate}%` : '-'}
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}
    </div>
  );
}

const btnStyle = {
  padding: '6px 14px',
  backgroundColor: '#2196F3',
  color: 'white',
  border: 'none',
  borderRadius: '4px',
  cursor: 'pointer',
};

const tableStyle = { width: '100%', borderCollapse: 'collapse', fontSize: '14px' };
const thStyle = { padding: '10px 8px', borderBottom: '2px solid #ddd', textAlign: 'left', whiteSpace: 'nowrap' };
const tdStyle = { padding: '8px', borderBottom: '1px solid #eee' };

export default StockDetail;
