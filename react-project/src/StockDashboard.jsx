import { useEffect, useState } from 'react';
import axios from 'axios';
import { Link } from 'react-router-dom';

const API_BASE = 'http://localhost:8080/api/stock';

function StockDashboard() {
  const [dailyData, setDailyData] = useState([]);
  const [prediction, setPrediction] = useState(null);
  const [accuracyStats, setAccuracyStats] = useState(null);
  const [todayAccuracy, setTodayAccuracy] = useState([]);
  const [tokenUsage, setTokenUsage] = useState(null);
  const [selectedDate, setSelectedDate] = useState(new Date().toISOString().split('T')[0]);
  const [loading, setLoading] = useState(false);

  useEffect(() => {
    loadData();
  }, [selectedDate]);

  const loadData = async () => {
    setLoading(true);
    try {
      const [dailyRes, predRes, accStatsRes, tokenRes] = await Promise.all([
        axios.get(`${API_BASE}/daily?date=${selectedDate}`, { withCredentials: true }).catch(() => ({ data: [] })),
        axios.get(`${API_BASE}/prediction/latest`, { withCredentials: true }).catch(() => ({ data: null })),
        axios.get(`${API_BASE}/accuracy/stats`, { withCredentials: true }).catch(() => ({ data: null })),
        axios.get(`${API_BASE}/token-usage`, { withCredentials: true }).catch(() => ({ data: null })),
      ]);

      setDailyData(dailyRes.data || []);
      setPrediction(predRes.data);
      setAccuracyStats(accStatsRes.data);
      setTokenUsage(tokenRes.data);

      // Load accuracy for selected date
      try {
        const accRes = await axios.get(`${API_BASE}/accuracy/${selectedDate}`, { withCredentials: true });
        setTodayAccuracy(accRes.data || []);
      } catch {
        setTodayAccuracy([]);
      }
    } catch (err) {
      console.error('데이터 로딩 실패', err);
    }
    setLoading(false);
  };

  const handleManualCollect = async () => {
    try {
      const res = await axios.post(`${API_BASE}/collect/manual`, {}, { withCredentials: true });
      alert(`${res.data.message} (${res.data.collectedCount}건)`);
      loadData();
    } catch (err) {
      alert('수집 실패: ' + (err.response?.data?.message || err.message));
    }
  };

  const formatNumber = (num) => {
    if (num == null) return '-';
    return num.toLocaleString();
  };

  return (
    <div style={{ padding: '20px', maxWidth: '1200px', margin: '0 auto' }}>
      <h2>증시 자동화 대시보드</h2>

      {/* 상단 통계 카드 */}
      <div style={{ display: 'flex', gap: '15px', marginBottom: '20px', flexWrap: 'wrap' }}>
        {accuracyStats && (
          <div style={cardStyle}>
            <h4 style={{ margin: '0 0 8px 0', color: '#666' }}>예측 성공률</h4>
            <div style={{ fontSize: '28px', fontWeight: 'bold', color: '#2196F3' }}>
              {accuracyStats.directionAccuracyRate}%
            </div>
            <div style={{ fontSize: '12px', color: '#999' }}>
              {accuracyStats.correctDirections}/{accuracyStats.totalEvaluations} 건
            </div>
          </div>
        )}
        {accuracyStats && (
          <div style={cardStyle}>
            <h4 style={{ margin: '0 0 8px 0', color: '#666' }}>평균 오차율</h4>
            <div style={{ fontSize: '28px', fontWeight: 'bold', color: '#FF9800' }}>
              {accuracyStats.averageErrorRate}%
            </div>
          </div>
        )}
        {tokenUsage && (
          <div style={cardStyle}>
            <h4 style={{ margin: '0 0 8px 0', color: '#666' }}>토큰 사용량</h4>
            <div style={{ fontSize: '16px' }}>
              입력: {formatNumber(tokenUsage.totalInputTokens)}<br/>
              출력: {formatNumber(tokenUsage.totalOutputTokens)}
            </div>
            <div style={{ fontSize: '14px', color: '#4CAF50', marginTop: '4px' }}>
              ~${tokenUsage.estimatedCostUSD} ({formatNumber(tokenUsage.estimatedCostKRW)}원)
            </div>
          </div>
        )}
        {tokenUsage && (
          <div style={cardStyle}>
            <h4 style={{ margin: '0 0 8px 0', color: '#666' }}>총 예측 횟수</h4>
            <div style={{ fontSize: '28px', fontWeight: 'bold' }}>
              {tokenUsage.totalPredictions}회
            </div>
          </div>
        )}
      </div>

      {/* 날짜 선택 + 수동 수집 */}
      <div style={{ display: 'flex', alignItems: 'center', gap: '10px', marginBottom: '20px' }}>
        <input
          type="date"
          value={selectedDate}
          onChange={(e) => setSelectedDate(e.target.value)}
          style={{ padding: '8px', fontSize: '14px' }}
        />
        <button onClick={loadData} style={btnStyle}>조회</button>
        <button onClick={handleManualCollect} style={{ ...btnStyle, backgroundColor: '#FF9800' }}>수동 수집</button>
        <Link to="/stock/accuracy" style={{ ...btnStyle, backgroundColor: '#9C27B0', textDecoration: 'none', color: 'white', display: 'inline-block' }}>
          정확도 이력
        </Link>
      </div>

      {loading && <p>로딩 중...</p>}

      {/* 예측 정확도 (당일) */}
      {todayAccuracy.length > 0 && (
        <div style={{ marginBottom: '20px' }}>
          <h3>예측 정확도 ({selectedDate})</h3>
          <div style={{ overflowX: 'auto' }}>
            <table style={tableStyle}>
              <thead>
                <tr style={{ backgroundColor: '#f5f5f5' }}>
                  <th style={thStyle}>종목코드</th>
                  <th style={thStyle}>종목명</th>
                  <th style={thStyle}>예측 방향</th>
                  <th style={thStyle}>예측 가격</th>
                  <th style={thStyle}>실제 종가</th>
                  <th style={thStyle}>오차율</th>
                  <th style={thStyle}>방향 적중</th>
                </tr>
              </thead>
              <tbody>
                {todayAccuracy.map((acc, idx) => (
                  <tr key={idx} style={{ backgroundColor: acc.directionCorrect ? '#E8F5E9' : '#FFEBEE' }}>
                    <td style={tdStyle}>{acc.stockCode}</td>
                    <td style={tdStyle}>{acc.stockName}</td>
                    <td style={tdStyle}>{acc.predictedDirection}</td>
                    <td style={tdStyle}>{formatNumber(acc.predictedPrice)}</td>
                    <td style={tdStyle}>{formatNumber(acc.actualClosePrice)}</td>
                    <td style={tdStyle}>{acc.errorRate != null ? `${acc.errorRate}%` : '-'}</td>
                    <td style={tdStyle}>{acc.directionCorrect ? 'O' : 'X'}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        </div>
      )}

      {/* 일별 주가 데이터 */}
      <h3>일별 주가 데이터 ({selectedDate})</h3>
      {dailyData.length === 0 ? (
        <p style={{ color: '#999' }}>해당 날짜에 수집된 데이터가 없습니다.</p>
      ) : (
        <div style={{ overflowX: 'auto' }}>
          <table style={tableStyle}>
            <thead>
              <tr style={{ backgroundColor: '#f5f5f5' }}>
                <th style={thStyle}>종목코드</th>
                <th style={thStyle}>종목명</th>
                <th style={thStyle}>시가</th>
                <th style={thStyle}>종가</th>
                <th style={thStyle}>고가</th>
                <th style={thStyle}>저가</th>
                <th style={thStyle}>거래량</th>
                <th style={thStyle}>등락률</th>
                <th style={thStyle}>수집시간</th>
              </tr>
            </thead>
            <tbody>
              {dailyData.map((stock, idx) => (
                <tr key={idx}>
                  <td style={tdStyle}>
                    <Link to={`/stock/detail/${stock.stockCode}`}>{stock.stockCode}</Link>
                  </td>
                  <td style={tdStyle}>{stock.stockName}</td>
                  <td style={tdStyle}>{formatNumber(stock.openPrice)}</td>
                  <td style={tdStyle}>{formatNumber(stock.closePrice)}</td>
                  <td style={tdStyle}>{formatNumber(stock.highPrice)}</td>
                  <td style={tdStyle}>{formatNumber(stock.lowPrice)}</td>
                  <td style={tdStyle}>{formatNumber(stock.volume)}</td>
                  <td style={{ ...tdStyle, color: stock.changeRate > 0 ? 'red' : stock.changeRate < 0 ? 'blue' : 'black' }}>
                    {stock.changeRate != null ? `${stock.changeRate > 0 ? '+' : ''}${stock.changeRate}%` : '-'}
                  </td>
                  <td style={tdStyle}>{stock.collectionTime === 'MORNING_9AM' ? '오전 9시' : '오후 3:30'}</td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}

      {/* 최신 예측 결과 */}
      {prediction && (
        <div style={{ marginTop: '20px' }}>
          <h3>최신 시장 예측 ({prediction.predictionDate})</h3>
          <div style={{ backgroundColor: '#f9f9f9', padding: '15px', borderRadius: '8px', whiteSpace: 'pre-wrap', lineHeight: '1.6' }}>
            {prediction.predictionResult}
          </div>
          <p style={{ fontSize: '12px', color: '#999', marginTop: '8px' }}>
            토큰 사용 - 입력: {formatNumber(prediction.inputTokens)}, 출력: {formatNumber(prediction.outputTokens)}
          </p>
        </div>
      )}
    </div>
  );
}

const cardStyle = {
  border: '1px solid #e0e0e0',
  borderRadius: '8px',
  padding: '15px 20px',
  minWidth: '180px',
  backgroundColor: 'white',
  boxShadow: '0 1px 3px rgba(0,0,0,0.1)',
};

const btnStyle = {
  padding: '8px 16px',
  backgroundColor: '#2196F3',
  color: 'white',
  border: 'none',
  borderRadius: '4px',
  cursor: 'pointer',
  fontSize: '14px',
};

const tableStyle = {
  width: '100%',
  borderCollapse: 'collapse',
  fontSize: '14px',
};

const thStyle = {
  padding: '10px 8px',
  borderBottom: '2px solid #ddd',
  textAlign: 'left',
  whiteSpace: 'nowrap',
};

const tdStyle = {
  padding: '8px',
  borderBottom: '1px solid #eee',
};

export default StockDashboard;
