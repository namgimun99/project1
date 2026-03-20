import { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import axios from 'axios';

const API_BASE = 'http://localhost:8080/api/stock';

function AccuracyHistory() {
  const [history, setHistory] = useState([]);
  const [stats, setStats] = useState(null);
  const [loading, setLoading] = useState(false);

  useEffect(() => {
    loadData();
  }, []);

  const loadData = async () => {
    setLoading(true);
    try {
      const [histRes, statsRes] = await Promise.all([
        axios.get(`${API_BASE}/accuracy/history`, { withCredentials: true }),
        axios.get(`${API_BASE}/accuracy/stats`, { withCredentials: true }),
      ]);
      setHistory(histRes.data || []);
      setStats(statsRes.data);
    } catch (err) {
      console.error('정확도 이력 로딩 실패', err);
    }
    setLoading(false);
  };

  const formatNumber = (num) => {
    if (num == null) return '-';
    return num.toLocaleString();
  };

  // Group by date
  const groupedByDate = {};
  history.forEach((item) => {
    if (!groupedByDate[item.predictionDate]) {
      groupedByDate[item.predictionDate] = [];
    }
    groupedByDate[item.predictionDate].push(item);
  });

  return (
    <div style={{ padding: '20px', maxWidth: '1200px', margin: '0 auto' }}>
      <div style={{ display: 'flex', alignItems: 'center', gap: '15px', marginBottom: '20px' }}>
        <Link to="/stock" style={{ textDecoration: 'none', fontSize: '18px' }}>← 대시보드</Link>
        <h2 style={{ margin: 0 }}>예측 정확도 이력</h2>
      </div>

      {/* 누적 통계 */}
      {stats && (
        <div style={{ display: 'flex', gap: '15px', marginBottom: '25px', flexWrap: 'wrap' }}>
          <div style={cardStyle}>
            <h4 style={{ margin: '0 0 5px 0', color: '#666' }}>누적 예측 성공률</h4>
            <div style={{ fontSize: '32px', fontWeight: 'bold', color: '#2196F3' }}>
              {stats.directionAccuracyRate}%
            </div>
            <div style={{ fontSize: '13px', color: '#999' }}>
              방향 적중 {stats.correctDirections} / 전체 {stats.totalEvaluations}
            </div>
          </div>
          <div style={cardStyle}>
            <h4 style={{ margin: '0 0 5px 0', color: '#666' }}>평균 가격 오차율</h4>
            <div style={{ fontSize: '32px', fontWeight: 'bold', color: '#FF9800' }}>
              {stats.averageErrorRate}%
            </div>
          </div>
        </div>
      )}

      {loading && <p>로딩 중...</p>}

      {/* 날짜별 그룹 */}
      {Object.entries(groupedByDate).map(([date, items]) => {
        const correctCount = items.filter((i) => i.directionCorrect).length;
        const dailyRate = Math.round((correctCount / items.length) * 100);

        return (
          <div key={date} style={{ marginBottom: '25px' }}>
            <h3 style={{ marginBottom: '8px' }}>
              {date}
              <span style={{ fontSize: '14px', color: '#666', marginLeft: '10px' }}>
                방향 적중: {correctCount}/{items.length} ({dailyRate}%)
              </span>
            </h3>
            <table style={tableStyle}>
              <thead>
                <tr style={{ backgroundColor: '#f5f5f5' }}>
                  <th style={thStyle}>종목코드</th>
                  <th style={thStyle}>종목명</th>
                  <th style={thStyle}>예측 방향</th>
                  <th style={thStyle}>예측 가격</th>
                  <th style={thStyle}>실제 종가</th>
                  <th style={thStyle}>오차율</th>
                  <th style={thStyle}>적중</th>
                </tr>
              </thead>
              <tbody>
                {items.map((acc, idx) => (
                  <tr key={idx} style={{ backgroundColor: acc.directionCorrect ? '#E8F5E9' : '#FFEBEE' }}>
                    <td style={tdStyle}>{acc.stockCode}</td>
                    <td style={tdStyle}>{acc.stockName}</td>
                    <td style={tdStyle}>{acc.predictedDirection}</td>
                    <td style={tdStyle}>{formatNumber(acc.predictedPrice)}</td>
                    <td style={tdStyle}>{formatNumber(acc.actualClosePrice)}</td>
                    <td style={tdStyle}>{acc.errorRate != null ? `${acc.errorRate}%` : '-'}</td>
                    <td style={{ ...tdStyle, fontWeight: 'bold' }}>
                      {acc.directionCorrect ? 'O' : 'X'}
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        );
      })}

      {Object.keys(groupedByDate).length === 0 && !loading && (
        <p style={{ color: '#999' }}>아직 평가된 예측이 없습니다. 데이터가 축적되면 자동으로 표시됩니다.</p>
      )}
    </div>
  );
}

const cardStyle = {
  border: '1px solid #e0e0e0',
  borderRadius: '8px',
  padding: '15px 20px',
  minWidth: '200px',
  backgroundColor: 'white',
  boxShadow: '0 1px 3px rgba(0,0,0,0.1)',
};

const tableStyle = { width: '100%', borderCollapse: 'collapse', fontSize: '14px' };
const thStyle = { padding: '10px 8px', borderBottom: '2px solid #ddd', textAlign: 'left' };
const tdStyle = { padding: '8px', borderBottom: '1px solid #eee' };

export default AccuracyHistory;
