import { useState, useEffect } from 'react';
import { useParams, useNavigate } from 'react-router-dom';
import { getGroup, addMember, getSettlement, leaveGroup, getBalances } from '../api/groupApi';
import { addExpense, getGroupExpenses, updateExpense, deleteExpense } from '../api/expenseApi';
import { useAuth } from '../context/AuthContext';
import './GroupDetail.css';

function GroupDetail() {
    const { groupId } = useParams();
    const navigate = useNavigate();
    const { user } = useAuth();

    const [group, setGroup] = useState(null);
    const [expenses, setExpenses] = useState([]);
    const [settlement, setSettlement] = useState([]);
    const [balances, setBalances] = useState([]);
    const [loading, setLoading] = useState(true);

    const [showAddMember, setShowAddMember] = useState(false);
    const [memberEmail, setMemberEmail] = useState('');

    const [showExpenseModal, setShowExpenseModal] = useState(false);
    const [editingExpenseId, setEditingExpenseId] = useState(null);
    const [description, setDescription] = useState('');
    const [totalAmount, setTotalAmount] = useState('');
    const [splits, setSplits] = useState({});
    const [expenseError, setExpenseError] = useState('');
    const [submitting, setSubmitting] = useState(false);

    const loadAll = async () => {
        try {
            const [groupRes, expensesRes, settlementRes, balancesRes] = await Promise.all([
                getGroup(groupId),
                getGroupExpenses(groupId),
                getSettlement(groupId),
                getBalances(groupId),
            ]);
            setGroup(groupRes.data);
            setExpenses(expensesRes.data);
            setSettlement(settlementRes.data);
            setBalances(balancesRes.data);
        } catch (err) {
            console.error(err);
        } finally {
            setLoading(false);
        }
    };

    useEffect(() => {
        loadAll();
    }, [groupId]);

    const handleAddMember = async (e) => {
        e.preventDefault();
        try {
            await addMember(groupId, { email: memberEmail });
            setMemberEmail('');
            setShowAddMember(false);
            loadAll();
        } catch (err) {
            alert(err.response?.data?.error || 'Failed to add member');
        }
    };

    const handleLeaveGroup = async () => {
        if (!window.confirm('Leave this group? You will lose access to its expenses.')) return;
        try {
            await leaveGroup(groupId);
            navigate('/');
        } catch (err) {
            alert(err.response?.data?.error || 'Failed to leave group');
        }
    };

    const openAddExpense = () => {
        const initialSplits = {};
        group.members.forEach((m) => {
            initialSplits[m.userId] = '';
        });
        setEditingExpenseId(null);
        setSplits(initialSplits);
        setDescription('');
        setTotalAmount('');
        setExpenseError('');
        setShowExpenseModal(true);
    };

    const openEditExpense = (exp) => {
        const initialSplits = {};
        group.members.forEach((m) => {
            const existing = exp.splits.find((s) => s.userId === m.userId);
            initialSplits[m.userId] = existing ? String(existing.shareAmount) : '';
        });
        setEditingExpenseId(exp.id);
        setSplits(initialSplits);
        setDescription(exp.description);
        setTotalAmount(String(exp.totalAmount));
        setExpenseError('');
        setShowExpenseModal(true);
    };

    const splitSum = Object.values(splits).reduce((sum, v) => sum + (parseFloat(v) || 0), 0);

    const handleSubmitExpense = async (e) => {
        e.preventDefault();
        setExpenseError('');

        const splitPayload = Object.entries(splits)
            .filter(([, amount]) => parseFloat(amount) > 0)
            .map(([userId, amount]) => ({
                userId: parseInt(userId),
                shareAmount: parseFloat(amount),
            }));

        const payload = {
            description,
            totalAmount: parseFloat(totalAmount),
            splits: splitPayload,
        };

        setSubmitting(true);
        try {
            if (editingExpenseId) {
                await updateExpense(groupId, editingExpenseId, payload);
            } else {
                await addExpense(groupId, payload);
            }
            setShowExpenseModal(false);
            loadAll();
        } catch (err) {
            setExpenseError(err.response?.data?.error || 'Failed to save expense');
        } finally {
            setSubmitting(false);
        }
    };

    const handleDeleteExpense = async (expenseId) => {
        if (!window.confirm('Delete this expense?')) return;
        try {
            await deleteExpense(groupId, expenseId);
            loadAll();
        } catch (err) {
            alert(err.response?.data?.error || 'Failed to delete expense');
        }
    };

    if (loading) return <div className="gd-page"><p style={{ padding: 40 }}>Loading...</p></div>;
    if (!group) return <div className="gd-page"><p style={{ padding: 40 }}>Group not found</p></div>;

    const isOwner = group.ownerId === user?.userId;
    const maxAbsBalance = Math.max(1, ...balances.map((b) => Math.abs(b.netBalance)));

    return (
        <div className="gd-page">
            <div className="gd-header">
                <button className="gd-back" onClick={() => navigate('/')}>← Back to groups</button>
                <h1>{group.name}</h1>
                <p>{group.description || 'No description'}</p>
            </div>

            <div className="gd-body">
                <div className="gd-main">
                    <div className="gd-section">
                        <div className="gd-section-header">
                            <h2>Expenses</h2>
                            <button className="gd-add-btn" onClick={openAddExpense}>+ Add expense</button>
                        </div>
                        {expenses.length === 0 ? (
                            <p className="gd-empty">No expenses yet. Add the first one.</p>
                        ) : (
                            expenses.map((exp) => {
                                const canModify = exp.paidByUserId === user?.userId || isOwner;
                                return (
                                    <div className="expense-item" key={exp.id}>
                                        <div className="expense-top">
                                            <strong>{exp.description}</strong>
                                            <div style={{ display: 'flex', alignItems: 'center', gap: 10 }}>
                                                <span className="expense-amount">₹{exp.totalAmount}</span>
                                                {canModify && (
                                                    <>
                                                        <button
                                                            onClick={() => openEditExpense(exp)}
                                                            style={{
                                                                background: 'none',
                                                                border: 'none',
                                                                color: '#8C8577',
                                                                fontSize: 12,
                                                                cursor: 'pointer',
                                                                padding: '2px 6px',
                                                            }}
                                                            title="Edit expense"
                                                        >
                                                            Edit
                                                        </button>
                                                        <button
                                                            onClick={() => handleDeleteExpense(exp.id)}
                                                            style={{
                                                                background: 'none',
                                                                border: 'none',
                                                                color: '#8C8577',
                                                                fontSize: 12,
                                                                cursor: 'pointer',
                                                                padding: '2px 6px',
                                                            }}
                                                            title="Delete expense"
                                                        >
                                                            ✕
                                                        </button>
                                                    </>
                                                )}
                                            </div>
                                        </div>
                                        <div className="expense-meta">Paid by {exp.paidByName}</div>
                                        <div className="expense-splits">
                                            {exp.splits.map((s) => (
                                                <span className="split-chip" key={s.userId}>
                                                    {s.userName}: ₹{s.shareAmount}
                                                </span>
                                            ))}
                                        </div>
                                    </div>
                                );
                            })
                        )}
                    </div>

                    <div className="gd-section">
                        <div className="gd-section-header">
                            <h2>Settlement</h2>
                        </div>
                        {settlement.length === 0 ? (
                            <p className="gd-empty">Everyone's settled up.</p>
                        ) : (
                            settlement.map((s, i) => (
                                <div className="settlement-item" key={i}>
                                    <span>{s.fromUserName} pays {s.toUserName}</span>
                                    <span className="settlement-amount">₹{s.amount}</span>
                                </div>
                            ))
                        )}
                    </div>
                </div>

                <div className="gd-main">
                    <div className="gd-section">
                        <div className="gd-section-header">
                            <h2>Members</h2>
                            {isOwner && (
                                <button className="gd-add-btn" onClick={() => setShowAddMember(true)}>+ Add</button>
                            )}
                        </div>
                        {group.members.map((m) => (
                            <div className="member-item" key={m.userId}>
                                <span className="member-name">{m.name}</span>
                                <span className="member-role">{m.role}</span>
                            </div>
                        ))}
                        {!isOwner && (
                            <button
                                onClick={handleLeaveGroup}
                                style={{
                                    background: 'none',
                                    border: '1px solid var(--line)',
                                    color: '#8C8577',
                                    fontSize: 13,
                                    padding: '8px 14px',
                                    borderRadius: 8,
                                    marginTop: 12,
                                    cursor: 'pointer',
                                    width: '100%',
                                }}
                            >
                                Leave group
                            </button>
                        )}
                    </div>

                    <div className="gd-section">
                        <div className="gd-section-header">
                            <h2>Balances</h2>
                        </div>
                        {balances.length === 0 ? (
                            <p className="gd-empty">No balances yet.</p>
                        ) : (
                            balances.map((b) => {
                                const isPositive = b.netBalance >= 0;
                                const widthPct = (Math.abs(b.netBalance) / maxAbsBalance) * 100;
                                return (
                                    <div className="balance-bar-wrap" key={b.userId}>
                                        <span className="balance-name">{b.userName}</span>
                                        <div className="balance-track">
                                            <div
                                                className={`balance-fill ${isPositive ? 'positive' : 'negative'}`}
                                                style={{ width: `${widthPct}%` }}
                                            />
                                        </div>
                                        <span className="balance-amount">
                                            {isPositive ? '+' : ''}₹{Math.abs(b.netBalance)}
                                        </span>
                                    </div>
                                );
                            })
                        )}
                    </div>
                </div>
            </div>

            {showAddMember && (
                <div className="modal-overlay" onClick={() => setShowAddMember(false)}>
                    <div className="modal-card" onClick={(e) => e.stopPropagation()}>
                        <h2>Add a member</h2>
                        <form onSubmit={handleAddMember} className="auth-form">
                            <label>
                                Email
                                <input
                                    type="email"
                                    value={memberEmail}
                                    onChange={(e) => setMemberEmail(e.target.value)}
                                    placeholder="friend@example.com"
                                    required
                                />
                            </label>
                            <div className="modal-actions">
                                <button type="button" className="modal-cancel" onClick={() => setShowAddMember(false)}>
                                    Cancel
                                </button>
                                <button type="submit" className="modal-submit">Add</button>
                            </div>
                        </form>
                    </div>
                </div>
            )}

            {showExpenseModal && (
                <div className="modal-overlay" onClick={() => setShowExpenseModal(false)}>
                    <div className="modal-card" onClick={(e) => e.stopPropagation()}>
                        <h2>{editingExpenseId ? 'Edit expense' : 'Add an expense'}</h2>
                        <form onSubmit={handleSubmitExpense} className="auth-form">
                            <label>
                                Description
                                <input
                                    type="text"
                                    value={description}
                                    onChange={(e) => setDescription(e.target.value)}
                                    placeholder="e.g. Dinner"
                                    required
                                />
                            </label>
                            <label>
                                Total amount (₹)
                                <input
                                    type="number"
                                    step="0.01"
                                    value={totalAmount}
                                    onChange={(e) => setTotalAmount(e.target.value)}
                                    placeholder="0.00"
                                    required
                                />
                            </label>

                            <div>
                                <label style={{ marginBottom: 8, display: 'block' }}>Split between</label>
                                {group.members.map((m) => (
                                    <div className="split-row" key={m.userId}>
                                        <span>{m.name}</span>
                                        <input
                                            type="number"
                                            step="0.01"
                                            value={splits[m.userId] || ''}
                                            onChange={(e) =>
                                                setSplits({ ...splits, [m.userId]: e.target.value })
                                            }
                                            placeholder="0.00"
                                        />
                                    </div>
                                ))}
                                <p className="split-sum-note">
                                    Split total: ₹{splitSum.toFixed(2)} / ₹{totalAmount || '0.00'}
                                </p>
                            </div>

                            {expenseError && <div className="auth-error">{expenseError}</div>}

                            <div className="modal-actions">
                                <button type="button" className="modal-cancel" onClick={() => setShowExpenseModal(false)}>
                                    Cancel
                                </button>
                                <button type="submit" className="modal-submit" disabled={submitting}>
                                    {submitting ? 'Saving...' : editingExpenseId ? 'Save changes' : 'Add expense'}
                                </button>
                            </div>
                        </form>
                    </div>
                </div>
            )}
        </div>
    );
}

export default GroupDetail;