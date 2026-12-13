import React, { useEffect, useState } from 'react';
import { useParams, useNavigate } from 'react-router-dom';
import { tripsAPI } from '../api/trips';
import { CheckCircle, Loader2, CreditCard, QrCode, User as UserIcon, IndianRupee, MapPin, Navigation, Banknote, Star } from 'lucide-react';
import { useToast } from '../context/ToastContext';
import UserHeader from '../components/Header';
import RatingModal from '../components/RatingModal';

const Payment = () => {
  const { tripId } = useParams();
  const navigate = useNavigate();
  const [trip, setTrip] = useState(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState(null);
  const [paying, setPaying] = useState(false);
  const [success, setSuccess] = useState(false);
  const [selectedMethod, setSelectedMethod] = useState('');
  const [showRating, setShowRating] = useState(false);
  const [ratingSubmitting, setRatingSubmitting] = useState(false);
  const { success: showToast, error: showError } = useToast();

  useEffect(() => {
    const fetchTrip = async () => {
      try { const data = await tripsAPI.getTripById(tripId); setTrip(data); }
      catch { setError('Could not load trip details.'); }
      finally { setLoading(false); }
    };
    fetchTrip();
  }, [tripId]);

  useEffect(() => { if (trip) setSelectedMethod(trip.paymentMethod || 'CASH'); }, [trip]);

  const handlePay = async () => {
    setPaying(true);
    try {
      await tripsAPI.payForTrip(tripId, selectedMethod);
      setSuccess(true);
      showToast('Simulated payment recorded');
    } catch { setError('Payment failed.'); }
    finally { setPaying(false); }
  };

  const handleRatingSubmit = async (rating, review) => {
    setRatingSubmitting(true);
    try {
      await tripsAPI.rateTrip(tripId, rating, review || undefined);
      showToast('Thank you for your review!');
      navigate('/user/dashboard');
    } catch {
      showError('Rating could not be saved. Check your trip history.');
    } finally {
      setRatingSubmitting(false);
    }
  };

  const handleRatingSkip = () => {
    navigate('/user/dashboard');
  };

  if (loading) return (
    <>
      <UserHeader />
      <div className="page-container flex items-center justify-center min-h-[60vh]">
        <Loader2 className="w-8 h-8 animate-spin text-brand-500" />
      </div>
    </>
  );
  if (error) return (
    <>
      <UserHeader />
      <div className="page-container flex items-center justify-center min-h-[60vh]">
        <p className="text-red-500">{error}</p>
      </div>
    </>
  );
  if (!trip) return null;

  if (success) return (
    <>
      <UserHeader />
      <div className="min-h-screen flex items-center justify-center bg-surface-50 dark:bg-surface-900 p-6">
        <div className="card p-10 max-w-md w-full text-center animate-fade-in-up">
          <div className="relative w-20 h-20 mx-auto mb-6">
            <div className="absolute inset-0 bg-emerald-100 dark:bg-emerald-900/20 rounded-full animate-ping opacity-30" />
            <CheckCircle className="relative w-20 h-20 text-emerald-500" />
          </div>
          <h1 className="text-2xl font-bold text-surface-900 dark:text-white mb-2">Simulated payment recorded</h1>
          <p className="text-surface-500 dark:text-surface-400 mb-6">How was your ride?</p>
          <div className="flex flex-col gap-3">
            <button
              onClick={() => setShowRating(true)}
              className="w-full flex items-center justify-center gap-2 px-6 py-3.5 rounded-xl font-semibold text-sm bg-gradient-to-r from-amber-500 to-yellow-500 hover:from-amber-600 hover:to-yellow-600 text-white shadow-lg shadow-amber-500/25 hover:shadow-amber-500/40 transition-all duration-300 active:scale-[0.98]"
            >
              <Star className="w-5 h-5" />
              Rate Your Ride
            </button>
            <button
              onClick={() => navigate('/user/dashboard')}
              className="w-full px-6 py-2.5 rounded-xl text-sm font-medium text-surface-500 dark:text-surface-400 hover:text-surface-700 dark:hover:text-surface-200 hover:bg-surface-100 dark:hover:bg-surface-700/50 transition-all duration-200"
            >
              Skip for now
            </button>
          </div>
        </div>
      </div>
      <RatingModal
        isOpen={showRating}
        onSubmit={handleRatingSubmit}
        onSkip={handleRatingSkip}
        driverName={trip?.driver?.username || trip?.driver?.name}
        isSubmitting={ratingSubmitting}
      />
    </>
  );

  const paymentMethods = [
    { id: 'CASH', name: 'Cash', icon: Banknote },
    { id: 'CARD', name: 'Card', icon: CreditCard },
    { id: 'UPI', name: 'UPI', icon: QrCode },
  ];

  return (
    <>
      <UserHeader />
      <div className="page-container">
        <div className="max-w-lg mx-auto px-4 py-8 sm:py-12">
          <div className="card p-6 sm:p-8">
            <h1 className="text-2xl font-bold text-surface-900 dark:text-white mb-6 text-center">Complete Payment</h1>

            {/* Trip Summary */}
            <div className="space-y-3 mb-6">
              <div className="flex items-start gap-3">
                <div className="w-7 h-7 rounded-lg bg-brand-50 dark:bg-brand-900/20 flex items-center justify-center mt-0.5">
                  <MapPin className="w-3.5 h-3.5 text-brand-600 dark:text-brand-400" />
                </div>
                <div className="min-w-0">
                  <p className="text-xs text-surface-500 uppercase">From</p>
                  <p className="text-sm text-surface-900 dark:text-white truncate">{trip.pickupLocation}</p>
                </div>
              </div>
              <div className="flex items-start gap-3">
                <div className="w-7 h-7 rounded-lg bg-emerald-50 dark:bg-emerald-900/20 flex items-center justify-center mt-0.5">
                  <Navigation className="w-3.5 h-3.5 text-emerald-600 dark:text-emerald-400" />
                </div>
                <div className="min-w-0">
                  <p className="text-xs text-surface-500 uppercase">To</p>
                  <p className="text-sm text-surface-900 dark:text-white truncate">{trip.destination}</p>
                </div>
              </div>
            </div>

            {/* Fare */}
            <div className="card p-4 bg-emerald-50 dark:bg-emerald-900/10 border-emerald-200 dark:border-emerald-800/30 mb-6">
              <div className="flex items-center justify-between">
                <span className="text-sm font-medium text-surface-600 dark:text-surface-400">Total Fare</span>
                <span className="text-2xl font-bold text-emerald-700 dark:text-emerald-400 flex items-center">
                  <IndianRupee className="w-5 h-5" />{trip.fare ? trip.fare.toFixed(2) : 'N/A'}
                </span>
              </div>
            </div>

            {!trip.paid ? (
              <>
                {/* Payment Method Selector */}
                <div className="mb-6">
                  <label className="input-label">Payment Method</label>
                  <div className="grid grid-cols-3 gap-3">
                    {paymentMethods.map(pm => {
                      const Icon = pm.icon;
                      return (
                        <button key={pm.id} type="button" onClick={() => setSelectedMethod(pm.id)} disabled={paying}
                          className={`p-3 rounded-xl border-2 text-center transition-all duration-200 ${
                            selectedMethod === pm.id
                              ? 'border-brand-500 bg-brand-50 dark:bg-brand-900/20'
                              : 'border-surface-200 dark:border-surface-700 hover:border-surface-300'
                          }`}>
                          <Icon className="w-5 h-5 mx-auto mb-1 text-surface-600 dark:text-surface-400" />
                          <span className="text-xs font-semibold text-surface-900 dark:text-white">{pm.name}</span>
                        </button>
                      );
                    })}
                  </div>
                </div>

                <p className="mb-4 text-sm">Simulation only. No money will move.</p>
                <button className="btn-primary w-full" onClick={handlePay}
                  disabled={paying || !selectedMethod || trip.status !== 'COMPLETED'}>
                  {paying ? 'Processing...' : trip.status === 'COMPLETED'
                    ? `Simulate ${selectedMethod} payment` : 'Complete the ride before paying'}
                </button>
              </>
            ) : (
              <div className="card p-4 bg-emerald-50 dark:bg-emerald-900/10 border-emerald-200 dark:border-emerald-800/30 text-center">
                <CheckCircle className="w-8 h-8 text-emerald-500 mx-auto mb-2" />
                <p className="text-sm font-semibold text-emerald-600 dark:text-emerald-400">Payment already completed</p>
              </div>
            )}
          </div>
        </div>
      </div>
    </>
  );
};

export default Payment;